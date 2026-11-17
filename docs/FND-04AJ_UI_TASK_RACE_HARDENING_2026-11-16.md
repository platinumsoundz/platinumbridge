# FND-04AJ — UI task registration/shutdown race hardening — 2026-11-16

Follow-up review found that the menu and feedback task sets were concurrent, but a task could still be scheduled on an asynchronous chat thread at the same time that `close()` took its cancellation snapshot. The callback lifecycle flag prevented the work from running after close, but that race could leave a completed/cancelled handle retained in the service set.

`PlatinumMenu` and `FeedbackCentre` now serialize task registration/completion against close using a dedicated task lock. A task is either registered before close snapshots the set, or sees the closed state and is cancelled; callbacks remove their handles under the same lock. The actual UI/feedback actions remain guarded by the plugin/service enabled state.

This is a narrow concurrency correction to the task ownership work in FND-04AA and FND-04AB. It does not change menu/feedback features or persistence formats.

Tests/build were not run. No live player or feedback data was changed.