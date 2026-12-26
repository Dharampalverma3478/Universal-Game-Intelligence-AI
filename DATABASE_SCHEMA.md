# Database Entity Relationship Design

Planned Room entities:
- CaptureSession 1:N FrameObservation
- FrameObservation 1:N TextDetection
- FrameObservation 1:N VisualDetection
- FrameObservation 1:N GameStateObservation
- GameStateObservation 0..1 GameRound
- GameRound 0..1 CrashResult
- GameRound 0..1 SpinResult
- SpinResult 1:N SpinSymbolObservation
- SymbolCatalog 1:N SpinSymbolObservation
- GameStateObservation 1:N ManualCorrection
- CaptureSession 1:N AnalysisRun
- StrategyDefinition 1:N BacktestRun
- ModelConfiguration 1:N AnalysisRun
- CaptureSession 1:N PrivacyConsent
- ExportHistory references exported session/range metadata

All records use stable IDs, UTC timestamps, source type, parser/model version where applicable, confidence and verification state. Corrections are append-only audit records; do not silently overwrite the original recognition.
