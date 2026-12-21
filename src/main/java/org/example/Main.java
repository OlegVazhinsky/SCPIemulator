package org.example;

import org.example.scpi.SCPIdevice;

public class Main {
    public static void main(String[] args) {
        SCPIdevice dev = new SCPIdevice("/devices/IT8906E-600-420.xml");
        System.out.println(dev.getName());   // IT8906E-600-420
    }
}