# Media Playback Specification

## Media Types
- Audio (mp3, wav)
- Video (mp4)

## Playback Rules
- Playback is local only
- No streaming
- Media starts immediately after UI state enters Playing
- Pause stops both audio and video
- Resume continues from last position

## Repeat Behavior
- Repeat can be enabled per lesson
- Repeat count can be finite or infinite
- No visual lag allowed between repeats
