package ca.uwaterloo.cs346.pidgin.di

import org.koin.core.module.Module

/**
 * The few dependencies that differ per platform: where the database file lives and
 * which HTTP engine Ktor uses. Each platform's source set provides the `actual` module
 * (androidMain, iosMain, jvmMain).
 */
expect val platformModule: Module
