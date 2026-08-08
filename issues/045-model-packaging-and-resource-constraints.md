# Issue 045: Model Packaging and Resource Constraints

## Objective
Configure model quantization (e.g. INT4) for the selected LLM (Gemma-2B or Qwen-1.5B) and set up local asset loading paths.

## Context
Standard LLM weights are too large for mobile storage and memory. Quantizing to 4-bit keeps the model size around 1-1.5GB, allowing it to fit in memory on mid-range Android devices.

## Scope
- Quantize target model to 4-bit (bin/task file format matching the runtime).
- Set up copy-from-assets or external download routines (from local SD card) to load model weights.
- Configure strict memory bounds to prevent OS Out-Of-Memory (OOM) kills.

## Requirements
1. Bundle or link a quantized model (e.g. Gemma-2B-IT INT4, size < 1.3GB).
2. Verify target file fits within app packaging limits or external download paths.
3. Configure model parameters: temperature = 0.1 (low randomness), max tokens = 128 (short responses).

## Dependencies
- #044: Offline LLM Runtime Evaluation

## Parallel Work
- Can be worked on in parallel with map data files.

## Acceptance Criteria
- Model file loads successfully from local storage.
- Memory usage does not exceed 1.5GB during loading phase.

## Testing
- Monitor Android Profiler RAM usage during model initialization.

## Definition of Done
- [ ] Quantized model compiled/acquired.
- [ ] Local asset loading logic implemented.
- [ ] Memory parameters verified.

## Out of Scope
- Prompt engineering (handled in #048).

## Suggested commit message
`feat: configure quantized 4-bit model files and local asset loading pathways`
