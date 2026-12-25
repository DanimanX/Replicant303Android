#pragma once

// 60-shape band-limited mipmapped wavetable bank ported from desktop
// Replicant303 (v1.0.22), self-contained with zero JUCE or Android
// dependencies so the host test suite and Android NDK share identical DSP.

#include <array>
#include <cstdint>
#include <vector>

namespace r303 {

enum class Waveform : int {
    // Classic analog (indices 0 and 1 keep the original 303 saw/square)
    Sawtooth = 0,
    Square,
    Triangle,
    Sine,
    SoftSaw,
    SkewSaw,

    // Pulse widths
    Pulse5,
    Pulse10,
    Pulse20,
    Pulse25,
    Pulse33,
    Pulse40,
    Pulse60,
    Pulse66,
    Pulse75,
    Pulse80,
    Pulse90,
    Pulse95,

    // Hard sync (integer ratios keep the shape periodic)
    Sync2,
    Sync3,
    Sync4,
    Sync5,
    Sync7,
    Sync8,

    // West-coast folding & rectification
    Fold2,
    Fold3,
    Fold4,
    Fold5,
    FoldSine,
    Rectified,

    // Harmonic / additive recipes
    OddStack,
    EvenStack,
    Organ,
    Octaves,
    Fifths,
    Bell,
    FormantA,
    FormantE,
    FormantO,
    Metallic,

    // Digital / quantised
    Bit2,
    Bit3,
    Bit4,
    Bit5,
    Steps4,
    Steps8,
    Steps16,
    ChipTriangle,
    SampleHold,
    PhaseDistSine,

    // Hybrid blends & non-linear shapes
    SawSquare,
    SawTriangle,
    SineSaw,
    TriSquare,
    AsymTriangle,
    SuperSaw,
    RingMod,
    ExpSaw,
    ReverseSaw,
    ClippedSine,

    Count
};

inline constexpr int kNumWaveforms = static_cast<int>(Waveform::Count);

struct WaveformSpec {
    const char* name = "";
    const char* family = "";
};

const WaveformSpec& getWaveformSpec(int index) noexcept;
const char* getWaveformName(int index) noexcept;
float evaluateWaveformShape(int index, double phase) noexcept;

class WavetableBank {
public:
    static constexpr int kTableSize = 2048;
    static constexpr int kNumMips = 11;              // 1024 .. 1 harmonics
    static constexpr int kMaxHarmonic = kTableSize / 2;

    static const WavetableBank& getInstance();

    const float* table(int waveform, int mip) const noexcept;

private:
    WavetableBank();

    std::array<std::vector<float>, static_cast<size_t>(kNumWaveforms) * kNumMips> tables_;
};

} // namespace r303
