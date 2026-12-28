package ru.practicum.shareit.item.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ItemBookingDto extends ItemDTO {
    private BookingShortDto lastBooking;
    private BookingShortDto nextBooking;
}