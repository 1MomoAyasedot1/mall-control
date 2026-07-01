package com.macro.mall.dto;

import lombok.Data;

@Data
public class OmsOrderCreateParam {
    private Long memberId;
    private Long productId;
    private Integer quantity;
    private String receiverProvince;
    private String receiverCity;
    private String receiverRegion;
    private String receiverDetailAddress;
    private String receiverName;
    private String receiverPhone;
}