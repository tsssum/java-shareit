package ru.practicum.shareit.booking.dto;

import lombok.Data;
import ru.practicum.shareit.booking.model.STATUS;

import java.time.LocalDateTime;

@Data
public class BookingDto {
    private Long id;
    private LocalDateTime start;
    private LocalDateTime end;
    private ItemShortDto item;
    private BookerShortDto booker;
    private STATUS status;

    public record ItemShortDto(Long id, String name) {
    }

    public record BookerShortDto(Long id) {
    }
}
