package com.finvasia.refer.reward.data.enums;

import com.finvasia.refer.reward.data.config.PropertiesConfig;
import java.util.Arrays;
import java.util.Optional;

public enum TransactionSubType {

    IMPS {
        @Override
        public double getCriteria(PropertiesConfig config) {
            return Double.parseDouble(config.getImpsCriteria());
        }
    },
    RTGS {
        @Override
        public double getCriteria(PropertiesConfig config) {
            return Double.parseDouble(config.getRtgsCriteria());
        }
    },
    NEFT {
        @Override
        public double getCriteria(PropertiesConfig config) {
            return Double.parseDouble(config.getNeftCriteria());
        }
    }, PAYEE_ADDITION {
        @Override
        public double getCriteria(PropertiesConfig config) {
            return 0.0;
        }
    };

    public abstract double getCriteria(PropertiesConfig config);

    public static Optional<TransactionSubType> fromString(String value){
        return Arrays.stream(values()).filter(transactionSubType -> transactionSubType.name().equalsIgnoreCase(value)).findFirst();
    }
}
