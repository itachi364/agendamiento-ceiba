package com.ceiba.agendamiento.domain.policy;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.port.HolidayProviderPort;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SchedulePolicyTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 6, 22);
    private static final LocalDate SATURDAY = LocalDate.of(2026, 6, 20);
    private static final LocalDate SUNDAY = LocalDate.of(2026, 6, 21);
    private static final LocalDate HOLIDAY = LocalDate.of(2026, 6, 23);

    @Test
    void rejectsNullHolidayProvider() {
        assertThatNullPointerException().isThrownBy(() -> new SchedulePolicy(null));
    }

    @Test
    void acceptsWeekdaySlotInsideWorkingHours() {
        policyWithoutHolidays().validateBookableSlot(MONDAY.atTime(17, 30));
    }

    @Test
    void acceptsSaturdaySlotInsideWorkingHours() {
        policyWithoutHolidays().validateBookableSlot(SATURDAY.atTime(12, 30));
    }

    @Test
    void rejectsNullSlot() {
        assertInvalidSlot(() -> policyWithoutHolidays().validateBookableSlot(null));
    }

    @Test
    void rejectsMinuteOutsideHalfHourBlock() {
        assertInvalidSlot(() -> policyWithoutHolidays().validateBookableSlot(MONDAY.atTime(8, 15)));
    }

    @Test
    void rejectsSlotWithSeconds() {
        assertInvalidSlot(() -> policyWithoutHolidays().validateBookableSlot(MONDAY.atTime(8, 0, 1)));
    }

    @Test
    void rejectsSlotWithNanos() {
        assertInvalidSlot(() -> policyWithoutHolidays().validateBookableSlot(LocalDateTime.of(2026, 6, 22, 8, 0, 0, 1)));
    }

    @Test
    void rejectsSundaySlot() {
        assertInvalidSlot(() -> policyWithoutHolidays().validateBookableSlot(SUNDAY.atTime(8, 0)));
    }

    @Test
    void rejectsHolidaySlot() {
        assertInvalidSlot(() -> policyWithHoliday().validateBookableSlot(HOLIDAY.atTime(8, 0)));
    }

    @Test
    void rejectsWeekdayBeforeStart() {
        assertInvalidSlot(() -> policyWithoutHolidays().validateBookableSlot(MONDAY.atTime(7, 30)));
    }

    @Test
    void rejectsWeekdayAtEndExclusive() {
        assertInvalidSlot(() -> policyWithoutHolidays().validateBookableSlot(MONDAY.atTime(18, 0)));
    }

    @Test
    void rejectsSaturdayBeforeStart() {
        assertInvalidSlot(() -> policyWithoutHolidays().validateBookableSlot(SATURDAY.atTime(7, 30)));
    }

    @Test
    void rejectsSaturdayAtEndExclusive() {
        assertInvalidSlot(() -> policyWithoutHolidays().validateBookableSlot(SATURDAY.atTime(13, 0)));
    }

    @Test
    void generatesWeekdaySlotsAndExcludesOccupiedSlot() {
        LocalDateTime occupied = MONDAY.atTime(8, 30);

        List<LocalDateTime> slots = policyWithoutHolidays().availableSlots(MONDAY, MONDAY, Set.of(occupied));

        assertThat(slots).hasSize(19)
                .contains(MONDAY.atTime(8, 0), MONDAY.atTime(17, 30))
                .doesNotContain(occupied);
    }

    @Test
    void generatesSaturdaySlots() {
        List<LocalDateTime> slots = policyWithoutHolidays().availableSlots(SATURDAY, SATURDAY, null);

        assertThat(slots).hasSize(10)
                .contains(SATURDAY.atTime(8, 0), SATURDAY.atTime(12, 30));
    }

    @Test
    void excludesSundayAndHolidayFromRange() {
        List<LocalDateTime> slots = policyWithHoliday().availableSlots(SATURDAY, HOLIDAY, List.of());

        assertThat(slots)
                .contains(SATURDAY.atTime(8, 0), MONDAY.atTime(8, 0))
                .doesNotContain(SUNDAY.atTime(8, 0), HOLIDAY.atTime(8, 0));
    }

    @Test
    void rejectsNullStartDateInAvailabilityRange() {
        assertInvalidSlot(() -> policyWithoutHolidays().availableSlots(null, MONDAY, List.of()));
    }

    @Test
    void rejectsNullEndDateInAvailabilityRange() {
        assertInvalidSlot(() -> policyWithoutHolidays().availableSlots(MONDAY, null, List.of()));
    }

    @Test
    void rejectsEndDateBeforeStartDate() {
        assertInvalidSlot(() -> policyWithoutHolidays().availableSlots(MONDAY, MONDAY.minusDays(1), List.of()));
    }

    private static SchedulePolicy policyWithoutHolidays() {
        return new SchedulePolicy(date -> false);
    }

    private static SchedulePolicy policyWithHoliday() {
        HolidayProviderPort holidayProvider = date -> date.equals(HOLIDAY);
        return new SchedulePolicy(holidayProvider);
    }

    private static void assertInvalidSlot(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(DomainException.class,
                        error -> assertThat(error.code()).isEqualTo(DomainErrorCode.INVALID_SCHEDULE_SLOT));
    }
}