# Files panes in Rexling

Open **Files** from the pane actions in a single-pane tab or from **Manage panes**. Rexling places a shared browser block beside the source pane, or focuses the existing Files block in the tab. Folder taps use the browser's `go_to`; directory reads use a shell on that host. File names are passed as data.

Ordinary folders are searched locally. Rex can truncate a directory reply even when the requested limit exceeds the entry count. A truncated result prompts for a name prefix, which Rexling sends back to the host after typing pauses. More specific prefixes can retrieve entries missing from the initial listing.

Rex owns each `com.superlogical.fs.browser` block and its selection. In the
Rexling pane list, **Download selected file** reads the current selection once,
then opens the existing download confirmation and Android save picker. Changing
the selection on another client while the picker is open does not retarget the
transfer.

## Server evidence, 29 December 2026

The local Mac advertised API revision 75. Shipyard and shulhi-x13 advertised
revision 65. All three advertised the browser flavor. The revision 65 catalog
includes `com.superlogical.fs.selected`. The revision 75 server also advertises
a dedicated viewer flavor.

On the Mac, a disposable session with a shell and a browser verified the
following behavior:

- After the browser UI is running, `selected` supplies the absolute path and
  kind of its selected item. An empty selection supplies no item. Opening the
  browser block alone did not start its interactive UI in the headless test.
- The shell implements `com.superlogical.terminal.list_dir`; the browser
  itself rejects that method.
- The filesystem creator's `download_begin` sends a tar archive. The terminal
  creator's `download_begin` sends the bytes of a regular file.
- Rexling resolves one regular file using a separate control connection and
  downloads its absolute path through a shell block in the same session with
  the same Rex host ID. This also applies when a session spans multiple hosts.
  A session without a matching shell reports that a terminal is needed.

## Live regression test

Run the ignored `download_live` test with its existing `REX_DOWNLOAD_*` fixture
variables. Set `REX_DOWNLOAD_BROWSER` to the ID of a browser block with the
fixture selected and set `REX_DOWNLOAD_BLOCK` to the same-host shell in that
disposable session. The test resolves the browser selection, streams the file,
and compares every byte with the fixture.
