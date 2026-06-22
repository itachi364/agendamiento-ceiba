package com.ceiba.agendamiento.domain.policy;

import com.ceiba.agendamiento.domain.exception.DomainErrorCode;
import com.ceiba.agendamiento.domain.exception.DomainException;
import com.ceiba.agendamiento.domain.port.HolidayProviderPort;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class SchedulePolicy {

    private static final LocalTime WEEKDAY_START = LocalTime.of(8, 0);
    private static final LocalTime WEEKDAY_END_EXCLUSIVE = LocalTime.of(18, 0);
    private static final LocalTime SATURDAY_START = LocalTime.of(8, 0);
    private static final LocalTime SATURDAY_END_EXCLUSIVE = LocalTime.of(13, 0);
    private static final int SLOT_MINUTES = 30;

    private final HolidayProviderPort holidayProvider;

    public SchedulePolicy(HolidayProviderPort holidayProvider) {
        this.holidayProvider = Objects.requireNonNull(holidayProvider, "holidayProvider es obligatorio.");
    }

    public void validateBookableSlot(LocalDateTime slot) {
        if (slot == null) {
            throw invalid("La franja de la cita es obligatoria.");
        }
        if (!isExactHalfHour(slot)) {
            throw invalid("La cita debe iniciar en una franja exacta de 30 minutos.");
        }
        if (!isWorkingDay(slot.toLocalDate())) {
            throw invalid("No hay atencion en domingos o festivos.");
        }
        if (!isWithinWorkingHours(slot)) {
            throw invalid("La cita esta fuera del horario de atencion.");
        }
    }

    public List<LocalDateTime> availableSlots(LocalDate startDate, LocalDate endDate,
                                              Collection<LocalDateTime> occupiedSlots) {
        validateDateRange(startDate, endDate);
        Set<LocalDateTime> occupied = new HashSet<>(occupiedSlots == null ? List.of() : occupiedSlots);
        List<LocalDateTime> slots = new ArrayList<>();
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            addDailySlots(current, occupied, slots);
            current = current.plusDays(1);
        }
        return List.copyOf(slots);
    }

    private void addDailySlots(LocalDate date, Set<LocalDateTime> occupied, List<LocalDateTime> slots) {
        if (!isWorkingDay(date)) {
            return;
        }
        LocalTime start = startTime(date);
        LocalTime endExclusive = endExclusive(date);
        for (LocalTime current = start; current.isBefore(endExclusive); current = current.plusMinutes(SLOT_MINUTES)) {
            LocalDateTime slot = LocalDateTime.of(date, current);
            if (!occupied.contains(slot)) {
                slots.add(slot);
            }
        }
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw invalid("El rango de fechas es obligatorio.");
        }
        if (endDate.isBefore(startDate)) {
            throw invalid("La fecha final no puede ser anterior a la fecha inicial.");
        }
    }

    private boolean isExactHalfHour(LocalDateTime slot) {
        return slot.getSecond() == 0
                && slot.getNano() == 0
                && (slot.getMinute() == 0 || slot.getMinute() == SLOT_MINUTES);
    }

    private boolean isWorkingDay(LocalDate date) {
        return date.getDayOfWeek() != DayOfWeek.SUNDAY && !holidayProvider.isHoliday(date);
    }

    private boolean isWithinWorkingHours(LocalDateTime slot) {
        LocalTime time = slot.toLocalTime();
        return !time.isBefore(startTime(slot.toLocalDate())) && time.isBefore(endExclusive(slot.toLocalDate()));
    }

    private LocalTime startTime(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SATURDAY ? SATURDAY_START : WEEKDAY_START;
    }

    private LocalTime endExclusive(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SATURDAY ? SATURDAY_END_EXCLUSIVE : WEEKDAY_END_EXCLUSIVE;
    }

    private DomainException invalid(String message) {
        return new DomainException(DomainErrorCode.INVALID_SCHEDULE_SLOT, message);
    }
}