package com.finvasia.help.support.data.config;

import org.springframework.stereotype.Component;

@Component
public class StaticConfig {

	private boolean mockResponseFlag = false;

	private boolean accountAggregatorResponseMockFlag = false;

	public boolean isMockResponseFlag() {
		return mockResponseFlag;
	}

	public void setMockResponseFlag(boolean mockResponseFlag) {
		this.mockResponseFlag = mockResponseFlag;
	}

	public boolean isAccountAggregatorResponseMockFlag() {
		return accountAggregatorResponseMockFlag;
	}

	public void setAccountAggregatorResponseMockFlag(boolean accountAggregatorResponseMockFlag) {
		this.accountAggregatorResponseMockFlag = accountAggregatorResponseMockFlag;
	}
}