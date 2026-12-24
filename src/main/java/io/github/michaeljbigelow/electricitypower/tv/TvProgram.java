package io.github.michaeljbigelow.electricitypower.tv;

import io.github.michaeljbigelow.electricitypower.block.PlayingBlockEntity;

/**
 * What a TV shows.
 *
 * @param source what plays the video, and therefore knows when it started: the TV itself, or a VCR next to it
 */
public record TvProgram(TvVideo video, PlayingBlockEntity source) {
}
