package com.finvasia.refer.reward.data.constants;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;

public interface Constants {

    final class ReferAndRewardDataServiceApi {

        private ReferAndRewardDataServiceApi() {
        }


        public static final String API_PREFIX = "/api";

        public static final String API_PROCESS_CUSTOMER = "/process-customer";

        public static final String API_PROCESS_TRANSACTION = "/process-transaction";

        public static final String API_PROCESS_EVENT = "/process-event";

        public static final String SET_DOWN_TIME_FLAG = "/setDownTimeFlag";

        public static final String GET_DOWN_TIME_FLAG = "/getDownTimeFlag";

        public static final String UNLOCK_REWARDS = "/unlock-rewards";


    }


    final class AuthenticationServiceApi {

        public static final String API_PREFIX = "/api";
        public static final String GET_AUTH_TOKEN = "/get-auth-token";

        private AuthenticationServiceApi() {
        }
    }

    final class EarnAndBurnServiceApi {

        public static final String API_PREFIX = "/api";
        public static final String BALANCE_CHECK = "/balance-check";
        public static final String BURN_COIN_INITIATE_ORDER = "/initiate-order";
        public static final String EARN_COIN = "/earn-coin";

        private EarnAndBurnServiceApi() {
        }
    }

    final class StringConstants {

        public static final String CUSTOMER_REGISTER = "Customer Register";
        public static final String TRANSACTION_PROCESS = "Transaction Process";
        public static final String EVENT_PROCESS = "Event Process";
        public static final String HTTP_METHOD = "POST";
        public static final String PAYLOAD = "";
        public static final String HTTP_SUCCESS = "200";
        public static final String SIGN_AUTH = "sign_auth";
        public static final String HMAC_SHA_256 = "HmacSHA256";
        public static final String SHA_256 = "SHA-256";
        public static final String AES_GCM_NO_PADDING = "AES/GCM/NoPadding";
        public static final String AES = "AES";
        public static final double AMOUNT = 1;
        public static final String BURN_COIN_CONFIRM_ORDER_SUCCESS = "The transaction has been completed successfully.";
        public static final String NARRATION = "Get Ready to Hop On for Jumpp Employee Engagement Activity!";
        public static final String REPORT_IDENTIFIER_1 = "Campaign_2";
        public static final String REPORT_IDENTIFIER_2 = "Campaign_2_Day1";
        public static final int POINT_VALIDITY = 12;
        public static final String DATE_FORMATTER = "ddMMMuuuu";
        public static final String TIME_FORMATTER = "HH:mm:ss";
        public static final String GAMING = "Gaming";

        public static final String BOOST = "Boost";
        public static final String CASH_BACK = "Cashback";
        public static final String POINT = "POINT";
        public static final String PAGE_NUMBER_VALIDATION = "Page number is required or must be numeric";
        public static final String PAGE_SIZE_VALIDATION = "Page size is required or must be numeric and default page size is 10";

        public static final String BBPS = "BBPS";
        public static final String BANK = "BANK";
        public static final String BBPS_TRANSACTION_TYPE = "BBPS_Payment";
        public static final String CLIENT_ID = "client_id";
        public static final String ACCESS_TOKEN = "access_token";
        public static final String BURN = "Burn";
        public static final String SUB_CLIENT_ID = "sub_client_id";
        public static final String ACTIVATION_SOURCE = "Scratch_Card";
        public static final String UNLOCK_REWARD_DATE_FORMATTER = "ddMMMyyyy";
        public static final String SUCCESS_REWARDS_MESSAGE = "Congratulations!\nYou've successfully completed your task and earned {coins} coins. Keep going to unlock more rewards and boosts!";
        public static final String MONTH_YEAR_FORMATE = "MMMM yyyy";
        public static final String REFERRAL_MESSAGE_KEY = "referralMessage";
        public static final String REFERRAL_CODE_PLACEHOLDER = "{REFERRAL_CODE}";
        public static final String DEFAULT_REFERRAL_MESSAGE = "Hey! You’ve got to try jUMPP 💸\nWeekly Boosts, and personalised AI insights 🚀\nUse my code {REFERRAL_CODE} to sign up. It’s valid for 14 days ✅";
        public static final String REFERRAL_VALIDATED = "Congratulations !! Referral Validated, you will earn boosts on completion of successful sign-up by referrer.";
        public static final String MESSAGE = "message";
        public static final String AMOUNT_KEY = "[amount]";
        public static final String REVELED_CARD_MESSAGE = "revealedCardMessage";
        public static final CharSequence COIN_KEY = "[coin]";
        public static final String PROVISIONAL_POINT_STATUS = "PROVISIONAL";
        public static final String ACTIVE_POINT_STATUS = "ACTIVE";
        public static final String CHECK_ELIGIBILITY_MESSAGE = "checkEligiblityMessage";
        public static final String REWARD_TITLE = "title";
        public static final String REWARD_MESSAGE = "reward_message";
        public static final String REVEALING_MESSAGE = "revealingMessage";
        public static final String REFERRAL_MESSAGE_ID = "referral";
        public static final List<String> pointStatus = List.of("ACTIVE", "PROVISIONAL");
        public static final Set<DayOfWeek> WEEKDAYS = Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
        public static final String CUSTOMER_IP = "customer_ip";

        private StringConstants() {
        }

        public static final boolean UNLOCK_REWARD = true;

    }

    final class TriggerCriteriaConstants {
        public static final String KYC_COMPLETION = "KYC Completion in 12 months";
        public static final String ACCOUNT_AGGREGATOR = "3 Bank Accounts Linked";
        public static final String BANK_TRANSFER = "1st {type} > INR {amount} /-";
        public static final String FIRST_PAYEE_ADDITION = "New Payee Added for Payment";
        public static final String BBPS_PAYMENT = " {type} > {amount}";
        public static final String BBPS_BILL_PAYMENT = " {count} Bill Payment";
        public static final String SAVING_ACCOUNT_OPENED = "New Bank Account Opened";
        public static final String REFERRAL_POINTS_EARNED = "Referral Points Earned";

        private TriggerCriteriaConstants() {

        }
    }


    final class RegexpPattern {

        public static final String MOBILE_PATTERN = "^\\d{10}$";
        public static final String ALPHA_PATTERN = "^[a-zA-Z0-9 ,.]{1,120}$";
        public static final String AMOUNT_PATTERN = "^(\\d{1,18})(\\.\\d{1,2})?$";
        public static final String NUMERIC_REGEX_PATTER = "^[0-9]+$";
        public static final String ID_PATTERN = "^[0-9]+$";

        public static final String ALPHA_NUMERIC_PATTERN = "^[A-Za-z0-9]+$";
        public static final String REFERRAL_CODE_REGEX = "^[A-Za-z0-9]{8}$";

        private RegexpPattern() {
        }

    }


    final class MockApiUrlMapping {

        public static final String API_PREFIX = "/api";
        public static final String API_MOCK = "/mock";

        private MockApiUrlMapping() {
        }
    }

    final class ResponseMessageConstants {

        public static final String RESPONSE_SUCCESS = "Success";
        public static final String PROCESS_START_SUCCESS = "Request Accepted Successfully";

        private ResponseMessageConstants() {
        }
    }

    final class DashBoardServiceApi {
        public static final String API_PREFIX = "/api";
        public static final String REWARD_LIST = "/reward-list";
    }

    final class RewardEligibilityApi {

        public static final String API_PREFIX = "/api";
        public static final String CHECK_REWARD_ELIGIBILITIES = "/check-reward-eligibilities";
        public static final String REFRESH_REFER_AND_REWARD_FILE = "/refresh-file";
    }

    final class TransactionHistoryApi {

        public static final String API_PREFIX = "/api";
        public static final String GET_REWARD_TRANSACTION_HISTORY = "/get-transaction-history";
    }

    final class ReferralRewardApi {

        public static final String API_PREFIX = "/api";
        public static final String GET_REFERRAL_CODE_V1_API = "/v1/referral/get-referral-code";
        public static final String APPLY_REFERRAL_CODE_V1_API = "/v1/referral/apply";
    }

    final class ProcessStatement {
        public static final String API_PREFIX = "/api";
        public static final String API_PROCESS_STATEMENT = "/process-statement";
    }

}
