package com.finvasia.help.support.data.constants;

public interface Constants {

    public final class ReferAndRewardDataServiceApi {

        private ReferAndRewardDataServiceApi() {
        }

        public static final String API_PREFIX = "/api";
    }

    interface RegexpPattern {

        public static final String NUMERIC_ONLY = "^[0-9]+$";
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
        public static final String REFRESH_SUCCESS = "Refresh Successfully";


    }


    public final class RefreshApi {

        private RefreshApi() {
        }

        public static final String API_PREFIX = "/api";
        public static final String REFRESH = "/refresh";
    }


}
