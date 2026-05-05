package com.finvasia.refer.reward.data.service;

import com.finvasia.common.constants.Constants;
import com.finvasia.common.dto.ResponseBO;
import com.finvasia.common.enums.ErrorMessageCodeEnum;
import com.finvasia.common.enums.LogLevelEnum;
import com.finvasia.common.logging.LoggerUtils;
import com.finvasia.common.utils.RestUtils;
import com.finvasia.nbdb.entity.RewardTransactionDetail;
import com.finvasia.refer.reward.data.config.PropertiesConfig;
import com.finvasia.refer.reward.data.dto.DigiGoldResponseData;
import com.finvasia.refer.reward.data.dto.DigiGoldResult;
import com.finvasia.refer.reward.data.dto.DigiGoldTransactionRequestDTO;
import com.finvasia.refer.reward.data.enums.DigitalGoldInputTypeEnum;
import com.finvasia.refer.reward.data.model.UserProfile;
import com.finvasia.refer.reward.data.util.Converter;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.lang.reflect.Type;
import java.math.BigDecimal;

@Service
public class RewardDigitalGoldService {
    private final UserProfile userProfile;
    private final RestUtils restUtils;
    private final PropertiesConfig propertiesConfig;
    private final Gson gson;
    private final LoggerUtils loggerUtils;
    private final Converter converter;

    public RewardDigitalGoldService(UserProfile userProfile, RestUtils restUtils, PropertiesConfig propertiesConfig, Gson gson, LoggerUtils loggerUtils, Converter converter) {
        this.userProfile = userProfile;
        this.restUtils = restUtils;
        this.propertiesConfig = propertiesConfig;
        this.gson = gson;
        this.loggerUtils = loggerUtils;
        this.converter = converter;
    }

    public DigiGoldResult callDigiGold(RewardTransactionDetail rewardTransactionDetail, String message) {

        DigiGoldTransactionRequestDTO request = generateRequestDigiGoldTransaction(rewardTransactionDetail,message);

        HttpHeaders httpHeaders = generateDigiGoldHeaders();

        loggerUtils.printLogStatement(LogLevelEnum.INFO,"Calling DigiGold reward-gold-transfer with request: {}",
                converter.convertJsonToObject(request));

        HttpEntity<DigiGoldTransactionRequestDTO> requestEntity = new HttpEntity<>(request, httpHeaders);
        try {
            String responseBody = restUtils.callPostWithHeaders(propertiesConfig.getDigitalGoldTransactionApiUrl(), requestEntity, ErrorMessageCodeEnum.SOMETHING_WENT_WRONG);

            if (StringUtils.hasText(responseBody)) {
                Type type = TypeToken.getParameterized(ResponseBO.class, DigiGoldResponseData.class).getType();
                ResponseBO<DigiGoldResponseData> digitalGoldTransactionResponse = gson.fromJson(responseBody,type);
                boolean success = digitalGoldTransactionResponse.getData().getMessage().equalsIgnoreCase("Gold transfer successful");
                return new DigiGoldResult(success, digitalGoldTransactionResponse.getData().getGoldAmount() != null ?
                                digitalGoldTransactionResponse.getData().getGoldAmount() : BigDecimal.ZERO);
            }
        } catch (Exception e) {
            loggerUtils.printLogStatement(LogLevelEnum.INFO, "Failed case for digi gold transaction api: {}", e);
        }

        return new DigiGoldResult(false, BigDecimal.ZERO);
    }

    public DigiGoldTransactionRequestDTO generateRequestDigiGoldTransaction(RewardTransactionDetail rewardTransactionDetail,String message){

        BigDecimal denomination = rewardTransactionDetail.getDenomination();
        DigiGoldTransactionRequestDTO.DigiGoldTransactionRequestDTOBuilder builder =
                DigiGoldTransactionRequestDTO.builder()
                        .userId(String.valueOf(userProfile.getNbUserId()))
                        .rewardTxnId(rewardTransactionDetail.getTransactionId())
                        .rewardReason(message);

        if (propertiesConfig.getIsdigitalGoldInputTypeGrams()) {
            builder.goldInputType(DigitalGoldInputTypeEnum.GRAMS.name())
                    .goldAmount(converter.formatDecimal(denomination, 4));
        } else {
            builder.goldInputType(DigitalGoldInputTypeEnum.RUPEES.name())
                    .buyPrice(converter.formatDecimal(denomination, 2));
        }
        return builder.build();
    }

    public HttpHeaders generateDigiGoldHeaders(){
        HttpHeaders httpsHeaders = new HttpHeaders();
        httpsHeaders.add(Constants.ApiHeaders.API_KEY, propertiesConfig.getInternalApiKey());
        httpsHeaders.add(Constants.ApiHeaders.API_SECRET, propertiesConfig.getInternalApiSecret());
        httpsHeaders.add("Content-Type", "application/json");
        return httpsHeaders;
    }

}
