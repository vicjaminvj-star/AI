package com.example

import com.example.brain.models.AiSentiment
import com.example.ui.components.SculptureChimeSynthesizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SculptureFeedbackUnitTest {

    @Test
    fun frequencyForSentiment_producesDistinctMusicalNotesAndPentatonicSteps() {
        val calm0 = SculptureChimeSynthesizer.frequencyForSentiment(AiSentiment.CALM, 0)
        val calm1 = SculptureChimeSynthesizer.frequencyForSentiment(AiSentiment.CALM, 1)
        val caution0 = SculptureChimeSynthesizer.frequencyForSentiment(AiSentiment.CAUTION, 0)
        val curious0 = SculptureChimeSynthesizer.frequencyForSentiment(AiSentiment.CURIOUS, 0)

        assertTrue("Consecutive taps should step upward in pitch", calm1 > calm0)
        assertTrue("Caution pitch should be calmer/lower than curious", caution0 < curious0)
        assertTrue("Frequencies should sit in pleasant audible range", calm0 in 350.0..1200.0)
    }

    @Test
    fun synthesizePulseSamples_generatesSoftBoundedAndDecayingWaveform() {
        val samples = SculptureChimeSynthesizer.synthesizePulseSamples(
            baseFrequencyHz = 523.25,
            sampleRate = SculptureChimeSynthesizer.DEFAULT_SAMPLE_RATE,
            durationMs = 260,
        )
        val expectedLength = (SculptureChimeSynthesizer.DEFAULT_SAMPLE_RATE * 260) / 1000
        assertEquals(expectedLength, samples.size)

        val peak = samples.maxOf { abs(it.toInt()) }
        assertTrue("Chime should be audible", peak > 1_000)
        assertTrue("Chime should stay soft and never clip", peak < (Short.MAX_VALUE * 0.35).toInt())

        val earlyEnergy = samples.take(3_000).maxOf { abs(it.toInt()) }
        val tailEnergy = samples.takeLast(1_500).maxOf { abs(it.toInt()) }
        assertTrue("Tail should decay softly relative to attack", tailEnergy < earlyEnergy)
    }
}
