# BrowserX

BrowserX is an integrated browser plugin for IntelliJ IDEA, allowing you to browse the web directly within your IDE.

![BrowserX Interface](images/browser.png)

## Features

- **Tabbed Browsing**: Open multiple web pages in tabs.
- **Bookmarks**: Save your favorite websites for quick access.
- **History**: Keep track of your browsing history.
- **Navigation Controls**: Back, forward, reload, and home buttons.
- **Integrated Tool Window**: Access the browser easily from the side panel.
- **Session Persistence**: Restores your tabs and bookmarks across IDE restarts.
- **Lazy Tab Restoration**: Restored pages load only when their tab is selected.
- **Find and Zoom**: Search within a page and adjust page zoom.
- **Downloads**: Save downloads to a configurable directory.
- **Private Tabs**: Browse in an isolated session without saving history.
- **Privacy Controls**: Clear BrowserX history and browser cookies.
- **Configurable**: Choose the home page, search engine, history limit, download location, and loaded-tab limit.
- **Developer Tools**: Open JCEF DevTools for the active BrowserX tab.
- **IDE Integration**: Open HTML files and URLs from editor, console, Project View, and Open in Browser menus.

### Bookmarks
![Bookmarks](images/bookmark.png)
Save and manage your favorite pages easily. | お気に入りのページを簡単に保存・管理できます。

## Installation

1. Open **Settings** (or **Preferences** on macOS) in IntelliJ IDEA.  
2. Navigate to **Plugins**.  
3. Search for **BrowserX** in the Marketplace.  
4. Click **Install**

## Usage

After installation, you can find the **BrowserX** tool window on the right side of the IDE. Click the icon to open the browser panel.  

### Keyboard Shortcuts (Default) | ショートカット
- Focus Address Bar: `Ctrl/Cmd + L`
- Open New Tab: `Ctrl/Cmd + T`
- Close Current Tab: `Ctrl/Cmd + W`
- Reload: `Ctrl/Cmd + R`
- Find in Page: `Ctrl/Cmd + F`
- Zoom: `Ctrl/Cmd + Plus/Minus`, reset with `Ctrl/Cmd + 0`
- DevTools: `Ctrl + Shift + I` on Windows/Linux, `Cmd + Option + I` on macOS
- Back / Forward: `Alt + Left / Right`
- Next / Previous Tab: `Ctrl + Tab` / `Ctrl + Shift + Tab`

### Open in BrowserX

Use **Open in BrowserX** from:

- HTML, HTM, XHTML, and SVG files in Project View
- The editor context menu when a URL is selected or the caret is on a URL
- The console context menu when the caret is on a URL
- The IDE **Open in Browser** / **View** menu area

BrowserX is integrated as an IDE action rather than being written into the external-browser executable list. This avoids leaving a broken browser entry behind when the plugin is disabled or uninstalled.

### Settings

Open the BrowserX overflow menu and select **Settings**, or open the IDE settings and search for **BrowserX**.

The search URL must contain `{query}`, for example:

```text
https://www.google.com/search?q={query}
```

## Development

This project is built using the IntelliJ Platform Plugin Template.

### Prerequisites
- JDK 17 or later
- IntelliJ IDEA (for development)

### Running the Plugin
To run the plugin from source, use the following Gradle task:
```bash
./gradlew runIde
```

### Running Tests
To execute the tests, run:
```bash
./gradlew check
```

## License
This project is licensed under the [LICENSE](LICENSE) file.

## Useful Links
- [JetBrains Marketplace](https://plugins.jetbrains.com)
- [IntelliJ Platform SDK Documentation](https://plugins.jetbrains.com/docs/intellij)
