import base64
import copy
import io
import json
import os
import unittest
from contextlib import redirect_stderr
from unittest.mock import patch

import review


class ReviewTests(unittest.TestCase):
    def test_anchors_across_hunks_and_renames(self):
        diff = {'old_path': 'old.kt', 'new_path': 'new.kt', 'diff':
                '@@ -3,2 +3,3 @@\n context\n-removed\n+added\n+extra\n@@ -20 +21 @@\n-last\n+next\n'}
        self.assertEqual(review.changed_lines(diff), {
            ('old.kt', 'new.kt', 'old', 4), ('old.kt', 'new.kt', 'new', 4),
            ('old.kt', 'new.kt', 'new', 5), ('old.kt', 'new.kt', 'old', 20),
            ('old.kt', 'new.kt', 'new', 21)})
        for patch_text in ('', 'Binary files differ', '@@ -1 +1 @@\n unchanged'):
            self.assertEqual(review.changed_lines({**diff, 'diff': patch_text}), set())
        self.assertEqual(review.changed_lines({**diff, 'diff': '@@ -0,0 +1 @@\n+new'}),
                         {('old.kt', 'new.kt', 'new', 1)})
        self.assertEqual(review.changed_lines({**diff, 'diff': '@@ -1 +0,0 @@\n-old'}),
                         {('old.kt', 'new.kt', 'old', 1)})

    def test_review_validation(self):
        value = {'summary': 'ok', 'findings': []}
        self.assertEqual(review.parse_review('```json\n' + json.dumps(value) + '\n```'), value)
        finding = {'path': 'a.kt', 'side': 'new', 'line': 1, 'body': 'bug'}
        self.assertEqual(review.parse_review(json.dumps({**value, 'findings': [finding]}))['findings'], [finding])
        invalid = ['not JSON', '[]', json.dumps({**value, 'summary': ''}),
                   json.dumps({**value, 'findings': [finding] * 11})]
        for changes in ({'side': 'both'}, {'line': 0}, {'line': True}, {'path': ''}, {'body': ''}):
            invalid.append(json.dumps({**value, 'findings': [{**finding, **changes}]}))
        for raw in invalid:
            with self.subTest(raw=raw), self.assertRaises((ValueError, review.ReviewError)):
                review.parse_review(raw)

    def test_safe_markdown(self):
        self.assertEqual(review.safe_markdown('@team\n/close\n  /approve\nnormal'),
                         '@\u200bteam\n\u200b/close\n\u200b  /approve\nnormal')

    def test_openrouter_single_request(self):
        response = {'choices': [{'finish_reason': 'stop', 'message': {
            'content': '{"summary":"ok","findings":[]}'}}]}
        with patch.object(review, 'request_json', return_value=response) as request:
            self.assertEqual(review.openrouter_review('secret', 'chosen/model', 'diff'),
                             {'summary': 'ok', 'findings': []})
            request.assert_called_once()
            args, kwargs = request.call_args
            self.assertEqual(args[0], 'https://openrouter.ai/api/v1/chat/completions')
            self.assertEqual(args[1], {'Authorization': 'Bearer secret'})
            self.assertEqual(args[3]['model'], 'chosen/model')
            self.assertFalse(args[3]['stream'])
            self.assertEqual(args[3]['messages'][1], {'role': 'user', 'content': 'diff'})
            self.assertNotIn('tools', args[3])
            self.assertEqual(kwargs['timeout'], 240)
        for bad in ({'error': {'message': 'private'}}, {'choices': []},
                    {'choices': [{'finish_reason': 'length'}]},
                    {'choices': [{'finish_reason': 'stop', 'message': {'content': None}}]}):
            with patch.object(review, 'request_json', return_value=bad), self.assertRaises(review.ReviewError):
                review.openrouter_review('secret', 'model', 'diff')

    def test_redirects_are_disabled(self):
        self.assertIsNone(review.NoRedirect().redirect_request(None, None, 302, '', {}, 'https://other'))

    def test_error_logs_do_not_leak_unexpected_messages(self):
        stderr = io.StringIO()
        with patch.object(review, 'run_review', side_effect=ValueError('SECRET')), redirect_stderr(stderr):
            self.assertEqual(review.main(), 1)
        self.assertNotIn('SECRET', stderr.getvalue())


class PipelineTests(unittest.TestCase):
    def setUp(self):
        self.head = 'a' * 40
        self.env = {'CI_PIPELINE_SOURCE': 'merge_request_event', 'CI_PROJECT_ID': '1',
                    'CI_MERGE_REQUEST_SOURCE_PROJECT_ID': '1', 'CI_MERGE_REQUEST_PROJECT_ID': '1',
                    'CI_MERGE_REQUEST_IID': '2', 'CI_COMMIT_SHA': self.head,
                    'CI_API_V4_URL': 'https://gitlab.example/api/v4',
                    'GITLAB_REVIEW_TOKEN': 'token', 'OPENROUTER_API_KEY': 'key', 'OPENROUTER_MODEL': 'model'}
        self.mr = {'state': 'opened', 'sha': self.head, 'diff_refs': {'head_sha': self.head}}
        self.version = {'head_commit_sha': self.head, 'state': 'collected',
                        'base_commit_sha': 'b' * 40, 'start_commit_sha': 'c' * 40,
                        'diffs': [{'old_path': 'a.kt', 'new_path': 'a.kt', 'diff': '@@ -0,0 +1 @@\n+bug'}]}
        self.finding = {'path': 'a.kt', 'side': 'new', 'line': 1, 'body': '[high] bug'}
        self.result = {'summary': 'Issue found', 'findings': [self.finding]}
        self.posts = []
        self.mr_reads = 0
        self.stale = self.resolve_fails = False

    def request(self, url, headers, method='GET', body=None, timeout=60):
        if method != 'GET':
            self.posts.append((url, method, body))
            if method == 'POST' and url.endswith('/discussions'):
                return {'id': 'd', 'notes': [{'id': 7}]}
            if method == 'PUT' and self.resolve_fails:
                raise review.ReviewError('Resolve failed.')
            return None
        if '/repository/files/' in url:
            return {'content': base64.b64encode(b'context').decode()}
        if url.endswith('/versions?per_page=1'):
            return [{'id': 3}]
        if url.endswith('/versions/3'):
            return self.version
        self.mr_reads += 1
        return {**self.mr, 'sha': 'f' * 40} if self.stale and self.mr_reads > 1 else self.mr

    def run_pipeline(self):
        with patch.dict(os.environ, self.env, clear=True), \
             patch.object(review, 'request_json', side_effect=self.request), \
             patch.object(review, 'openrouter_review', return_value=self.result):
            review.run_review()

    def test_posts_summary_and_resolves_valid_inline(self):
        self.run_pipeline()
        self.assertEqual([p[1] for p in self.posts], ['POST', 'POST', 'PUT'])
        position = self.posts[1][2]['position']
        self.assertEqual(position['new_line'], 1)
        self.assertEqual(position['head_sha'], self.head)
        self.assertEqual(self.posts[2][2], {'resolved': True})

    def test_invalid_anchor_stays_in_summary(self):
        self.result['findings'] = [{**self.finding, 'line': 10}]
        self.run_pipeline()
        self.assertEqual(len(self.posts), 1)
        self.assertIn('a.kt:10', self.posts[0][2]['body'])

    def test_stale_or_incomplete_reviews_never_post(self):
        for kind in ('stale', 'collapsed', 'too_large', 'version'):
            with self.subTest(kind=kind):
                version = copy.deepcopy(self.version)
                self.stale = kind == 'stale'
                self.mr_reads = 0
                if kind in ('collapsed', 'too_large'):
                    self.version['diffs'][0][kind] = True
                if kind == 'version':
                    self.version['state'] = 'overflow'
                with self.assertRaises(review.ReviewError):
                    self.run_pipeline()
                self.assertEqual(self.posts, [])
                self.version = version

    def test_failed_resolution_deletes_inline_note(self):
        self.resolve_fails = True
        with self.assertRaises(review.ReviewError):
            self.run_pipeline()
        self.assertEqual(self.posts[-1][1], 'DELETE')
        self.assertTrue(self.posts[-1][0].endswith('/discussions/d/notes/7'))

    def test_fork_and_non_mr_pipeline_rejected_before_network(self):
        for changes in ({'CI_PIPELINE_SOURCE': 'push'}, {'CI_MERGE_REQUEST_SOURCE_PROJECT_ID': '9'}):
            with patch.dict(os.environ, {**self.env, **changes}, clear=True), \
                 patch.object(review, 'request_json') as request, self.assertRaises(review.ReviewError):
                review.run_review()
            request.assert_not_called()


if __name__ == '__main__':
    unittest.main()
