package com.codev.commerce.reporting;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.constraints.Min;
import java.util.List;

@RestController
@RequestMapping("/api/admin/reports")
@Validated
@Api(tags = "Admin Reports")
public class AdminReportController {

    private final ReportingService reportingService;

    public AdminReportController(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @GetMapping("/revenue")
    @ApiOperation("Generate revenue and order status summary")
    public RevenueReportResponse revenueSummary() {
        return reportingService.buildRevenueSummary();
    }

    @GetMapping("/tax-summary")
    @ApiOperation("Generate regional tax collection summary for paid and fulfilled orders")
    public List<RegionalTaxSummaryResponse> regionalTaxSummary(
            @RequestParam(defaultValue = "1") @Min(1) int minOrders) {
        return reportingService.buildRegionalTaxSummary(minOrders);
    }
}
