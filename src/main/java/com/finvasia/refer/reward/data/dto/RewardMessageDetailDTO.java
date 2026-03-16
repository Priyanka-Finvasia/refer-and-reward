package com.finvasia.refer.reward.data.dto;

import lombok.Data;

@Data
public class RewardMessageDetailDTO {

    private String message;
    private String revealingMessage;
    private String revealedCardMessage;

    private String unrevealedTitle;
    private String unrevealedMessage;

    private String revealedTitle;
    private String revealedMessage;
}
