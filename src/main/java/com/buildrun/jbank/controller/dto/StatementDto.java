package com.buildrun.jbank.controller.dto;

import java.util.List;

public record StatementDto(WalletDto wallet,
                           List<StatementItemDto> statement,
                           PaginationDto pagination) {
}
