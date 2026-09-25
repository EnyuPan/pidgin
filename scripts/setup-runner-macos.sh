#!/usr/bin/env bash

set -euo pipefail

GITLAB_URL="https://git.uwaterloo.ca"
DEFAULT_IMAGE="alpine:latest"

echo "====================================="
echo "      Pidgin GitLab Runner Setup"
echo "====================================="
echo

# ------------------------------------------------------------
# Check macOS
# ------------------------------------------------------------

if [[ "$(uname -s)" != "Darwin" ]]; then
    echo "ERROR: This script is for macOS."
    exit 1
fi

# ------------------------------------------------------------
# Check Docker Desktop
# ------------------------------------------------------------

if [[ ! -d "/Applications/Docker.app" ]]; then
    echo "ERROR: Docker Desktop is not installed."
    echo
    echo "Install Docker Desktop first:"
    echo "https://www.docker.com/products/docker-desktop/"
    exit 1
fi

# Docker Desktop sometimes installs the CLI outside PATH.
if ! command -v docker >/dev/null 2>&1; then
    if [[ -x "/Applications/Docker.app/Contents/Resources/bin/docker" ]]; then
        export PATH="/Applications/Docker.app/Contents/Resources/bin:$PATH"
    fi
fi

if ! command -v docker >/dev/null 2>&1; then
    echo "ERROR: Docker CLI could not be found."
    echo "Start Docker Desktop and reopen your terminal."
    exit 1
fi

echo "Checking Docker..."

if ! docker info >/dev/null 2>&1; then
    echo
    echo "ERROR: Docker Desktop is installed but Docker is not running."
    echo
    echo "Start Docker Desktop, wait for it to finish starting, then"
    echo "run this script again."
    exit 1
fi

echo "Docker is running."

# ------------------------------------------------------------
# Check default Docker socket
# ------------------------------------------------------------

if [[ ! -S "/var/run/docker.sock" ]]; then
    echo
    echo "ERROR: /var/run/docker.sock does not exist."
    echo
    echo "GitLab Runner needs access to the default Docker socket."
    echo
    echo "In Docker Desktop:"
    echo "  Settings"
    echo "  -> Advanced"
    echo "  -> Enable 'Allow the default Docker socket to be used'"
    echo
    echo "Then restart Docker Desktop and run this script again."
    exit 1
fi

echo "Docker socket is available."

# ------------------------------------------------------------
# Install GitLab Runner
# ------------------------------------------------------------

if command -v gitlab-runner >/dev/null 2>&1; then
    echo "GitLab Runner is already installed:"
    gitlab-runner --version | head -n 1
else
    echo
    echo "Installing GitLab Runner..."

    ARCH="$(uname -m)"

    case "$ARCH" in
        arm64)
            RUNNER_ARCH="arm64"
            ;;
        x86_64)
            RUNNER_ARCH="amd64"
            ;;
        *)
            echo "ERROR: Unsupported architecture: $ARCH"
            exit 1
            ;;
    esac

    sudo curl -L \
        --output /usr/local/bin/gitlab-runner \
        "https://s3.dualstack.us-east-1.amazonaws.com/gitlab-runner-downloads/latest/binaries/gitlab-runner-darwin-${RUNNER_ARCH}"

    sudo chmod +x /usr/local/bin/gitlab-runner

    echo "GitLab Runner installed."
fi

# ------------------------------------------------------------
# Get runner token
# ------------------------------------------------------------

echo
read -r -s -p "Paste the Pidgin runner token (glrt-...): " RUNNER_TOKEN
echo

if [[ ! "$RUNNER_TOKEN" == glrt-* ]]; then
    echo "ERROR: That does not look like a GitLab runner authentication token."
    exit 1
fi

RUNNER_NAME="pidgin-$(whoami)-$(scutil --get ComputerName 2>/dev/null || hostname)"

echo
echo "Registering:"
echo "  $RUNNER_NAME"
echo

# ------------------------------------------------------------
# Register
# ------------------------------------------------------------

gitlab-runner register \
    --non-interactive \
    --url "$GITLAB_URL" \
    --token "$RUNNER_TOKEN" \
    --executor "docker" \
    --docker-image "$DEFAULT_IMAGE"

# Get token out of this shell as soon as possible.
unset RUNNER_TOKEN

# ------------------------------------------------------------
# Install/start service
# ------------------------------------------------------------

echo
echo "Starting GitLab Runner..."

# install fails if the service already exists, so handle that.
if ! gitlab-runner status >/dev/null 2>&1; then
    cd "$HOME"
    gitlab-runner install || true
fi

gitlab-runner start || gitlab-runner restart

echo
echo "====================================="
echo "       Pidgin Runner Ready"
echo "====================================="
echo
echo "Docker:"
docker --version

echo
echo "GitLab Runner:"
gitlab-runner --version | head -n 1

echo
echo "Runner status:"
gitlab-runner status || true

echo
echo "Setup complete."
echo "Your computer can now accept Pidgin CI jobs while"
echo "Docker Desktop is running and you are logged in."
