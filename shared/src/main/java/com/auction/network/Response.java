package com.auction.network;

import java.io.Serializable;

public class Response implements Serializable {
  private static final long serialVersionUID = 1L;
  private boolean success;
  private String message;
  private Object data;
  // constructor + getter
}
