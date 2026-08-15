package com.videostreaming.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.videostreaming.entity.AgeRating;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ContentAccessServiceTest {

    private final ContentAccessService accessService = new ContentAccessService();

    @ParameterizedTest(name = "{0} profile accessing {1} video is {2}")
    @MethodSource("accessMatrix")
    void appliesExplicitAgeAccessMatrix(AgeRating profileRating, AgeRating videoRating, boolean expected) {
        assertEquals(expected, accessService.canAccess(profileRating, videoRating));
    }

    private static Stream<Arguments> accessMatrix() {
        return Stream.of(
                Arguments.of(AgeRating.KIDS, AgeRating.KIDS, true),
                Arguments.of(AgeRating.KIDS, AgeRating.TEEN, false),
                Arguments.of(AgeRating.KIDS, AgeRating.ADULT, false),
                Arguments.of(AgeRating.KIDS, AgeRating.ALL, true),
                Arguments.of(AgeRating.TEEN, AgeRating.KIDS, true),
                Arguments.of(AgeRating.TEEN, AgeRating.TEEN, true),
                Arguments.of(AgeRating.TEEN, AgeRating.ADULT, false),
                Arguments.of(AgeRating.TEEN, AgeRating.ALL, true),
                Arguments.of(AgeRating.ADULT, AgeRating.KIDS, true),
                Arguments.of(AgeRating.ADULT, AgeRating.TEEN, true),
                Arguments.of(AgeRating.ADULT, AgeRating.ADULT, true),
                Arguments.of(AgeRating.ADULT, AgeRating.ALL, true),
                Arguments.of(AgeRating.ALL, AgeRating.KIDS, true),
                Arguments.of(AgeRating.ALL, AgeRating.TEEN, true),
                Arguments.of(AgeRating.ALL, AgeRating.ADULT, true),
                Arguments.of(AgeRating.ALL, AgeRating.ALL, true));
    }
}
