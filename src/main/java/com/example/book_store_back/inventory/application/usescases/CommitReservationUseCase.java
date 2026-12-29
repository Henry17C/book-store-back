package com.example.book_store_back.inventory.application.usescases;

import com.example.book_store_back.inventory.application.dtos.reservation.CommitReservationCommand;

public interface CommitReservationUseCase {
    void execute(CommitReservationCommand command);
}