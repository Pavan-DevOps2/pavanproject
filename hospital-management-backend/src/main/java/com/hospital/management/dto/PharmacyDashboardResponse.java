package com.hospital.management.dto;

import java.math.BigDecimal;
import java.util.List;

public record PharmacyDashboardResponse(
    long activeMedicinesCount,
    long activeSuppliersCount,
    long totalStockUnits,
    long lowStockCount,
    long expiringSoonCount,
    long expiredWithStockCount,
    long todayBillsCount,
    BigDecimal todaySalesNet,
    BigDecimal todayCollectedAmount,
    long todayIpIssuesCount,
    List<MedicineMasterResponse> lowStockMedicines,
    List<MedicineStockBatchResponse> expiringBatches
) {}
