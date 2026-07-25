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
- Open New Tab: Use the "+" button in the toolbar.
- Close Current Tab: Use the "x" button on the tab.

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
