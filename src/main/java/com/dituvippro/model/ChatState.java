package com.dituvippro.model;

public record ChatState(boolean group,boolean manage,boolean muted,String notice,Message pin,
                        boolean blocking,boolean blocked) {}
