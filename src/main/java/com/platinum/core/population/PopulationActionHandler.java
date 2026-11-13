package com.platinum.core.population;

@FunctionalInterface
public interface PopulationActionHandler {
    PopulationActionResult execute(PopulationActionContext context) throws Exception;
}
