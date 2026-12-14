package com.merchantplatform.merchant.service;

import com.merchantplatform.merchant.dto.*;
import com.merchantplatform.merchant.entity.*;
import com.merchantplatform.merchant.repository.*;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MerchantBusinessHoursService {

    private final MerchantBusinessHoursRepository hoursRepository;
    private final MerchantBusinessHolidayRepository holidayRepository;

    /**
     * Save or replace weekly business hours.
     * Exactly seven days must be supplied.
     */
    @Transactional
    public List<BusinessHoursResponse> saveWeeklyHours(
            Long merchantId,
            BusinessHoursRequest request) {

        validateMerchantId(merchantId);

        if (request == null || request.getWeeklyHours() == null
                || request.getWeeklyHours().size() != 7) {
            throw new IllegalArgumentException(
                    "Business hours must contain all seven days");
        }

        Set<DayOfWeek> days = new HashSet<>();

        for (BusinessDayRequest day : request.getWeeklyHours()) {

            if (day.getDayOfWeek() == null
                    || !days.add(day.getDayOfWeek())) {
                throw new IllegalArgumentException(
                        "Each weekday must be supplied exactly once");
            }

            validateTimes(
                    day.isClosed(),
                    day.getOpeningTime(),
                    day.getClosingTime());
        }

        if (days.size() != 7) {
            throw new IllegalArgumentException(
                    "Monday to Sunday business hours are required");
        }

        hoursRepository.deleteByMerchantId(merchantId);
        hoursRepository.flush();

        List<MerchantBusinessHours> entities =
                request.getWeeklyHours().stream()
                        .map(day -> MerchantBusinessHours.builder()
                                .merchantId(merchantId)
                                .dayOfWeek(day.getDayOfWeek())
                                .openingTime(day.isClosed()
                                        ? null : day.getOpeningTime())
                                .closingTime(day.isClosed()
                                        ? null : day.getClosingTime())
                                .closed(day.isClosed())
                                .build())
                        .toList();

        return hoursRepository.saveAll(entities)
                .stream()
                .sorted(Comparator.comparing(
                        MerchantBusinessHours::getDayOfWeek))
                .map(this::toHoursResponse)
                .toList();
    }

    /**
     * Get weekly schedule.
     */
    @Transactional(readOnly = true)
    public List<BusinessHoursResponse> getWeeklyHours(Long merchantId) {

        validateMerchantId(merchantId);

        return hoursRepository
                .findByMerchantIdOrderByDayOfWeekAsc(merchantId)
                .stream()
                .map(this::toHoursResponse)
                .toList();
    }

    /**
     * Add a holiday or special working day.
     */
    @Transactional
    public BusinessHolidayResponse addHoliday(
            Long merchantId,
            BusinessHolidayRequest request) {

        validateMerchantId(merchantId);

        if (request == null
                || request.getHolidayDate() == null
                || request.getHolidayName() == null
                || request.getHolidayName().isBlank()) {

            throw new IllegalArgumentException(
                    "Holiday date and name are required");
        }

        if (request.getHolidayDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Holiday date cannot be in the past");
        }

        validateTimes(
                request.isClosed(),
                request.getOpeningTime(),
                request.getClosingTime());

        if (holidayRepository.findByMerchantIdAndHolidayDate(
                merchantId, request.getHolidayDate()).isPresent()) {

            throw new IllegalArgumentException(
                    "Holiday already exists for this date");
        }

        MerchantBusinessHoliday holiday =
                MerchantBusinessHoliday.builder()
                        .merchantId(merchantId)
                        .holidayDate(request.getHolidayDate())
                        .holidayName(request.getHolidayName().trim())
                        .closed(request.isClosed())
                        .openingTime(request.isClosed()
                                ? null : request.getOpeningTime())
                        .closingTime(request.isClosed()
                                ? null : request.getClosingTime())
                        .createdAt(Instant.now())
                        .build();

        return toHolidayResponse(
                holidayRepository.save(holiday));
    }

    /**
     * Get upcoming holidays.
     */
    @Transactional(readOnly = true)
    public List<BusinessHolidayResponse> getHolidays(Long merchantId) {

        validateMerchantId(merchantId);

        return holidayRepository
                .findByMerchantIdAndHolidayDateGreaterThanEqualOrderByHolidayDateAsc(
                        merchantId, LocalDate.now())
                .stream()
                .map(this::toHolidayResponse)
                .toList();
    }

    /**
     * Delete a holiday.
     */
    @Transactional
    public void deleteHoliday(Long merchantId, Long holidayId) {

        validateMerchantId(merchantId);

        MerchantBusinessHoliday holiday =
                holidayRepository.findByIdAndMerchantId(
                                holidayId, merchantId)
                        .orElseThrow(() -> new NoSuchElementException(
                                "Holiday not found"));

        holidayRepository.delete(holiday);
    }

    private void validateTimes(
            boolean closed,
            java.time.LocalTime openingTime,
            java.time.LocalTime closingTime) {

        if (closed) {
            if (openingTime != null || closingTime != null) {
                throw new IllegalArgumentException(
                        "Closed days must not have opening or closing times");
            }
            return;
        }

        if (openingTime == null || closingTime == null) {
            throw new IllegalArgumentException(
                    "Opening and closing times are required");
        }

        if (!openingTime.isBefore(closingTime)) {
            throw new IllegalArgumentException(
                    "Closing time must be after opening time");
        }
    }

    private void validateMerchantId(Long merchantId) {
        if (merchantId == null || merchantId <= 0) {
            throw new IllegalArgumentException(
                    "Valid merchantId is required");
        }
    }

    private BusinessHoursResponse toHoursResponse(
            MerchantBusinessHours entity) {

        return BusinessHoursResponse.builder()
                .dayOfWeek(entity.getDayOfWeek())
                .openingTime(entity.getOpeningTime())
                .closingTime(entity.getClosingTime())
                .closed(entity.isClosed())
                .build();
    }

    private BusinessHolidayResponse toHolidayResponse(
            MerchantBusinessHoliday entity) {

        return BusinessHolidayResponse.builder()
                .id(entity.getId())
                .holidayDate(entity.getHolidayDate())
                .holidayName(entity.getHolidayName())
                .closed(entity.isClosed())
                .openingTime(entity.getOpeningTime())
                .closingTime(entity.getClosingTime())
                .build();
    }
}