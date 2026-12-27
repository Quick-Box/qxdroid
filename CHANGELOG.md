# Changelog

## [1.3.0] - 2026-12-23

### Added
- Added a publish log on the Cloud page for Qx, SHV, and HTTP card publishing results and errors. The log can be filtered to errors and cleared.
- Added a configurable sender for read cards sent to the Qx server. The default is `qxdroid`; leaving it empty omits the sender.

### Changed
- Updated the `pushReadCard` request to send the card and optional sender in the format expected by `qxeventd`.
- Changed the `qxqx.org` connection preset user to `qxanonymous`.
- Respect the “Post to Qx server” setting when publishing cards.
