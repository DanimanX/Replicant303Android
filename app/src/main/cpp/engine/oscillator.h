#pragma once

#include "dsp_common.h"

namespace r303 {

// Band-limited mipmapped wavetable VCO covering the 60-shape bank.
// Matches desktop Replicant303 v1.0.22: linear interpolation, Nyquist-safe mip
// selection, ~1 ms crossfade on mip transitions, and control-rate cached tuning.
class Oscillator303 {
public:
    Oscillator303() = default;

    void prepare(double newSampleRate) noexcept;
    void reset() noexcept;

    void setWaveform(Waveform wave) noexcept;
    void setFrequency(float freqHz) noexcept;
    void setTuningSemi(float semi) noexcept;

    int waveformIndex() const noexcept { return waveformIndex_; }
    int mipLevel() const noexcept { return mipLevel_; }
    bool isMipCrossfading() const noexcept {
        return mipCrossfade_ < 1.0f && previousTable_ != nullptr;
    }

    float process() noexcept;

private:
    static constexpr int kTableSize = WavetableBank::kTableSize;

    void updateMipLevel() noexcept;
    float renderTable(const float* table) const noexcept;

    double sampleRate_ = 44100.0;

    int waveformIndex_ = 0;
    const WavetableBank* bank_ = nullptr;
    const float* currentTable_ = nullptr;
    int mipLevel_ = 0;

    float targetFreq_ = 110.0f;
    float actualFreq_ = 110.0f;
    float tuningSemi_ = 0.0f;
    float tuningFactor_ = 1.0f; // pow(2, semi/12), cached off the audio per-sample path

    float phase_ = 0.0f;
    float phaseInc_ = 0.0f;

    float mipCrossfade_ = 1.0f;
    float mipCrossfadeInc_ = 0.0f;
    const float* previousTable_ = nullptr;
};

} // namespace r303
