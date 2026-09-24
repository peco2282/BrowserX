<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Add browser-panel keyboard shortcuts for common tab and navigation actions.
- Add find-in-page and page zoom controls.
- Add configurable downloads with completion notifications.
- Add isolated private tabs that are excluded from history and session restoration.
- Add BrowserX settings for home and search URLs, tab restoration, history, downloads, and memory limits.
- Add browsing-data clearing and HTTP/HTTPS security indicators.
- Add a DevTools toolbar action and standard browser shortcut.
- Add Open in BrowserX actions for HTML files and URLs in editor, console, Project View, and browser-related menus.
- Add dedicated BrowserX tool window and action icons for light and dark themes.

### Changed

- Add support for IntelliJ IDEA 2026.2.
- Restore background tabs lazily to reduce startup work and memory usage.
- Suspend the least recently used background browsers when the configured loaded-tab limit is exceeded.
- Encode search queries correctly and make the search provider configurable.
- Make the reload control stop an in-progress page load.
- Keep a usable tab open when the final tab is closed.

## [1.0.0] - 2026-07-25

### Added

- Initial release of BrowserX.
- **Tabbed Browsing**: Support for multiple web pages open in separate tabs.
- **Navigation Controls**: Standard browser controls including back, forward, reload, and home buttons.
- **Bookmarks**: Ability to save and manage favorite websites.
- **History**: Tracking and viewing of browsing history.
- **Session Persistence**: Automatic restoration of tabs and bookmarks across IDE restarts.
- **Tool Window Integration**: Seamless access via the IntelliJ IDEA tool window panel.
