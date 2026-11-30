package com.portail.employes.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class WorkingDaysTest {

    @ParameterizedTest(name = "Pâques {0} = {1}")
    @CsvSource({"2024, 2024-03-31", "2025, 2025-04-20", "2026, 2026-04-05", "2027, 2027-03-28"})
    void computesEasterSunday(int year, LocalDate expected) {
        assertThat(WorkingDays.easterSunday(year)).isEqualTo(expected);
    }

    @Test
    void fullWeekHasFiveWorkingDays() {
        // Monday 8 June 2026 -> Sunday 14 June 2026
        assertThat(WorkingDays.between(LocalDate.of(2026, 6, 8), LocalDate.of(2026, 6, 14))).isEqualTo(5);
    }

    @Test
    void weekendOnlyHasNoWorkingDay() {
        assertThat(WorkingDays.between(LocalDate.of(2026, 6, 13), LocalDate.of(2026, 6, 14))).isZero();
    }

    @Test
    void excludesFixedAndMovablePublicHolidays() {
        // Week of 11 May 2026: Ascension is Thursday 14 May -> 4 working days
        assertThat(WorkingDays.between(LocalDate.of(2026, 5, 11), LocalDate.of(2026, 5, 15))).isEqualTo(4);
        // Christmas week 2026: Friday 25 December is a holiday
        assertThat(WorkingDays.between(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 25))).isEqualTo(4);
        assertThat(WorkingDays.isPublicHoliday(LocalDate.of(2026, 4, 6))).isTrue();  // Lundi de Pâques
        assertThat(WorkingDays.isPublicHoliday(LocalDate.of(2026, 5, 25))).isTrue(); // Lundi de Pentecôte
        assertThat(WorkingDays.isPublicHoliday(LocalDate.of(2026, 7, 14))).isTrue();
        assertThat(WorkingDays.isPublicHoliday(LocalDate.of(2026, 7, 15))).isFalse();
    }

    @Test
    void singleDay() {
        assertThat(WorkingDays.between(LocalDate.of(2026, 6, 10), LocalDate.of(2026, 6, 10))).isEqualTo(1);
    }

    @Test
    void listsElevenNamedHolidaysInDateOrder() {
        var holidays = WorkingDays.holidays(2026);
        assertThat(holidays).hasSize(11);
        assertThat(new java.util.ArrayList<>(holidays.keySet())).isSorted();
        assertThat(holidays.get(LocalDate.of(2026, 5, 14))).isEqualTo("Ascension");
    }
}
