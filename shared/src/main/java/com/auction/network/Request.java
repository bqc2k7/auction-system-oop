package com.auction.network;

import java.io.Serializable;

public class Request implements Serializable {
  private static final long serialVersionUID = 1L;
  private RequestType type;
  private Object payload; // User, Bid, Long, etc.
  // constructor + getter
}
