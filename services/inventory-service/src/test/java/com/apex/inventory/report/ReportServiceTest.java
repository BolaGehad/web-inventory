package com.apex.inventory.report;

import com.apex.inventory.branch.BranchService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class ReportServiceTest {
    private final ReportService service = new ReportService(mock(ReportRepository.class), mock(BranchService.class));
    @Test void rejectsInvalidReportPeriods() {
        assertThrows(IllegalArgumentException.class, () -> service.report(null, true, null, 0, "week", 60));
        assertThrows(IllegalArgumentException.class, () -> service.report(null, true, null, 366, "week", 60));
        assertThrows(IllegalArgumentException.class, () -> service.report(null, true, null, 30, "month", 60));
        assertThrows(IllegalArgumentException.class, () -> service.report(null, true, null, 30, "day", 0));
    }
}
