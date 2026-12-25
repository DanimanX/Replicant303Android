#include "oscillator.h"

namespace r303 {

void Oscillator303::prepare(double newSampleRate) noexcept {
    sampleRate_ = std::max(1000.0, newSampleRate);
    // ~1 ms ramp at the current rate hides table swaps during fast slides.
    mipCrossfadeInc_ = static_cast<float>(1.0 / (0.001 * sampleRate_));
    bank_ = &WavetableBank::getInstance();

    setWaveform(static_cast<Waveform>(waveformIndex_));
    setFrequency(targetFreq_);
}

void Oscillator303::reset() noexcept {
    phase_ = 0.0f;
    mipCrossfade_ = 1.0f;
    previousTable_ = nullptr;
}

void Oscillator303::setWaveform(Waveform wave) noexcept {
    waveformIndex_ = clampi(static_cast<int>(wave), 0, kNumWaveforms - 1);
    if (bank_ != nullptr) currentTable_ = bank_->table(waveformIndex_, mipLevel_);
}

void Oscillator303::setFrequency(float freqHz) noexcept {
    targetFreq_ = freqHz;
    const float tuned = targetFreq_ * tuningFactor_;
    actualFreq_ = clampf(tuned, 10.0f, static_cast<float>(sampleRate_ * 0.45));
    phaseInc_ = actualFreq_ / static_cast<float>(sampleRate_);
    updateMipLevel();
}

void Oscillator303::setTuningSemi(float semi) noexcept {
    tuningSemi_ = semi;
    tuningFactor_ = std::pow(2.0f, semi / 12.0f);
    setFrequency(targetFreq_);
}

void Oscillator303::updateMipLevel() noexcept {
    const float allowed = 0.45f * static_cast<float>(sampleRate_) / std::max(1.0f, actualFreq_);

    int level = 0;
    int harmonics = WavetableBank::kMaxHarmonic;
    while (harmonics > allowed && level < WavetableBank::kNumMips - 1) {
        harmonics >>= 1;
        ++level;
    }

    if (level == mipLevel_ && currentTable_ != nullptr) return;

    if (bank_ != nullptr && currentTable_ != nullptr) {
        previousTable_ = currentTable_;
        mipCrossfade_ = 0.0f;
    }

    mipLevel_ = level;
    if (bank_ != nullptr) currentTable_ = bank_->table(waveformIndex_, mipLevel_);
}

float Oscillator303::renderTable(const float* table) const noexcept {
    const float position = phase_ * static_cast<float>(kTableSize);
    int index0 = static_cast<int>(position);
    if (index0 < 0) {
        index0 = 0;
    } else if (index0 >= kTableSize) {
        index0 = kTableSize - 1;
    }

    const int index1 = (index0 + 1) & (kTableSize - 1);
    const float fraction = position - static_cast<float>(index0);

    const float a = table[index0];
    const float b = table[index1];
    return a + fraction * (b - a);
}

float Oscillator303::process() noexcept {
    phase_ += phaseInc_;
    if (phase_ >= 1.0f) phase_ -= 1.0f;

    if (currentTable_ == nullptr) return 0.0f;

    float out = renderTable(currentTable_);
    if (mipCrossfade_ < 1.0f && previousTable_ != nullptr) {
        const float old = renderTable(previousTable_);
        mipCrossfade_ = std::min(1.0f, mipCrossfade_ + mipCrossfadeInc_);
        out = old + (out - old) * mipCrossfade_;
        if (mipCrossfade_ >= 1.0f) previousTable_ = nullptr;
    }
    return out;
}

} // namespace r303
