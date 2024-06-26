package com.finvasia.refer.reward.data.constants;

public interface Constants {

    public final class ReferAndRewardDataServiceApi {

        private ReferAndRewardDataServiceApi() {
        }

        public static final String API_PREFIX = "/api";

        public static final String API_PROCESS_CUSTOMER = "/process-customer";

        public static final String API_PROCESS_TRANSACTION = "/process-transaction";

        public static final String API_PROCESS_EVENT = "/process-event";
    }

    public final class AuthenticationServiceApi {

        private AuthenticationServiceApi() {
        }
        public static final String API_PREFIX = "/api";
        public static final String GET_AUTH_TOKEN = "/get-auth-token";
    }

    public final class StringConstants {

        private StringConstants() {
        }

        public static final String UPDATED_BY = "System";

        public static final String CUSTOMER_REGISTER = "Customer Register";

        public static final String TRANSACTION_PROCESS = "Transaction Process";

        public static final String EVENT_PROCESS = "Event Process";
    }

    interface RegexpPattern {

        public static final String NUMERIC_ONLY = "^[0-9]+$";

        public static final String MOBILE_PATTERN = "^\\d{10}$";

        public static final String ALPHA_PATTERN = "^[a-zA-Z0-9 ,.]{1,120}$";
    }

    public final class MockApiUrlMapping {

        private MockApiUrlMapping() {
        }

        public static final String API_PREFIX = "/api";
        public static final String API_MOCK = "/mock";
    }

    public final class ResponseMessageConstants {

        private ResponseMessageConstants() {
        }

        public static final String RESPONSE_SUCCESS = "Success";
        public static final String PROCESS_START_SUCCESS = "Request Accepted Successfully";


    }


}
