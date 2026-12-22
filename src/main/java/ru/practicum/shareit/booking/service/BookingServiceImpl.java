package ru.practicum.shareit.booking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingMapper;
import ru.practicum.shareit.booking.dto.BookingState;
import ru.practicum.shareit.booking.model.Booking;
import ru.practicum.shareit.booking.model.STATUS;
import ru.practicum.shareit.booking.repository.BookingRepository;
import ru.practicum.shareit.exceptions.BadRequestException;
import ru.practicum.shareit.exceptions.ForbiddenException;
import ru.practicum.shareit.exceptions.NotFoundException;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.LinkedList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookingServiceImpl implements BookingService {
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final ItemRepository itemRepository;

    private static final Sort SORT = Sort.by(Sort.Direction.DESC, "start", "id");

    @Override
    @Transactional
    public BookingDto createBooking(Long userId, BookingCreateDto dto) {
        User booker = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден: " + userId));

        Item item = itemRepository.findById(dto.getItemId())
                .orElseThrow(() -> new NotFoundException("Вещь не найдена: " + dto.getItemId()));

        if (item.getOwner().getId().equals(userId)) {
            throw new NotFoundException("Нельзя забронировать собственную вещь");
        }

        if (!Boolean.TRUE.equals(item.getAvailable())) {
            throw new BadRequestException("Вещь недоступна для бронирования");
        }

        if (!dto.getEnd().isAfter(dto.getStart())) {
            throw new BadRequestException("Дата окончания должна быть позже даты начала");
        }

        Booking booking = BookingMapper.toBooking(dto);

        booking.setBooker(booker);
        booking.setItem(item);
        booking.setStatus(STATUS.WAITING);

        return BookingMapper.mapToBookingDto(bookingRepository.save(booking));
    }

    @Override
    @Transactional
    public BookingDto approveBooking(Long userId, Long bookingId, boolean approved) {
        Booking booking = findBookingById(bookingId);

        if (!booking.getItem().getOwner().getId().equals(userId)) {
            throw new ForbiddenException("Изменить статус может только владелец вещи");
        }

        if (booking.getStatus() != STATUS.WAITING) {
            throw new BadRequestException("Бронирование уже обработано");
        }

        booking.setStatus(approved ? STATUS.APPROVED : STATUS.REJECTED);
        return BookingMapper.mapToBookingDto(bookingRepository.save(booking));
    }

    @Override
    public BookingDto getBooking(Long userId, Long bookingId) {
        Booking booking = findBookingById(bookingId);

        if (booking.getBooker().getId().equals(userId) || booking.getItem().getOwner().getId().equals(userId)) {
            return BookingMapper.mapToBookingDto(booking);
        } else {
            throw new NotFoundException("Бронирование недоступно");
        }
    }

    @Override
    public List<BookingDto> getUserBookings(Long userId, BookingState state) {
        checkUserExists(userId);
        LocalDateTime now = LocalDateTime.now();

        List<Booking> bookings = new LinkedList<>();

        switch (state) {
            case ALL:
                bookings = bookingRepository.findByBookerId(userId, SORT);
                break;
            case CURRENT:
                bookings = bookingRepository.findByBookerIdAndStartLessThanEqualAndEndAfter(userId, now, now, SORT);
                break;

            case PAST:
                bookings = bookingRepository.findByBookerIdAndEndLessThanEqual(userId, now, SORT);
                break;

            case FUTURE:
                bookings = bookingRepository.findByBookerIdAndStartAfter(userId, now, SORT);
                break;

            case WAITING:
                bookings = bookingRepository.findByBookerIdAndStatus(userId, STATUS.WAITING, SORT);
                break;

            case REJECTED:
                bookings = bookingRepository.findByBookerIdAndStatus(userId, STATUS.REJECTED, SORT);
                break;
        }
        ;

        return bookings.stream()
                .map(BookingMapper::mapToBookingDto)
                .toList();
    }

    @Override
    public List<BookingDto> getOwnerBookings(Long userId, BookingState state) {
        checkUserExists(userId);

        LocalDateTime now = LocalDateTime.now();

        List<Booking> bookings = new LinkedList<>();

        switch (state) {
            case ALL:
                bookings = bookingRepository.findByItemOwnerId(userId, SORT);
                break;
            case CURRENT:
                bookings = bookingRepository.findByItemOwnerIdAndStartLessThanEqualAndEndAfter(userId, now, now, SORT);
                break;

            case PAST:
                bookings = bookingRepository.findByItemOwnerIdAndEndLessThanEqual(userId, now, SORT);
                break;

            case FUTURE:
                bookings = bookingRepository.findByItemOwnerIdAndStartAfter(userId, now, SORT);
                break;

            case WAITING:
                bookings = bookingRepository.findByItemOwnerIdAndStatus(userId, STATUS.WAITING, SORT);
                break;

            case REJECTED:
                bookings = bookingRepository.findByItemOwnerIdAndStatus(userId, STATUS.REJECTED, SORT);
                break;
        }
        ;

        return bookings.stream()
                .map(BookingMapper::mapToBookingDto)
                .toList();
    }

    private Booking findBookingById(Long bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Бронирование не найдено: " + bookingId));
    }

    private void checkUserExists(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("Пользователь не найден: " + userId);
        }
    }
}
