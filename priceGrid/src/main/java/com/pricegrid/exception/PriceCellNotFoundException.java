package com.pricegrid.exception;

public class PriceCellNotFoundException extends RuntimeException {

    public PriceCellNotFoundException(int height, int width) {
        super("Price cell not found for height " + height + " and width " + width);
    }
}
