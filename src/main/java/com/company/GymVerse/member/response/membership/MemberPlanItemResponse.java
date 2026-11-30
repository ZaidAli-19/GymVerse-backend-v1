package com.company.GymVerse.member.response.membership;

import com.company.GymVerse.models.tenant.enums.DiscountType;
import com.company.GymVerse.models.tenant.enums.PlanTheme;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Active non-trial membership plan item exposed in the member plan catalog.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberPlanItemResponse {

    private Long id;
    private String name;
    private String description;
    private Long tierId;
    private String tierName;
    private PlanTheme themeKey;
    private List<String> facilities;
    private BigDecimal basePrice;
    private DiscountType discountType;
    private BigDecimal discountValue;
    private BigDecimal finalPrice;
    private boolean hasOffer;
    private Integer durationDays;
}
