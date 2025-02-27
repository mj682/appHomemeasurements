package be.hvwebsites.homemeasurements.entities;

import java.util.ArrayList;
import java.util.List;

import be.hvwebsites.homemeasurements.constants.SpecificData;
import be.hvwebsites.homemeasurements.viewmodels.EntitiesViewModel;

public class EntityInterface {
    private List<String> entityList = new ArrayList<>();
    private List<Location> locationList = new ArrayList<>();
    private List<Meter> meterList = new ArrayList<>();
    private List<Measurement> measurementList = new ArrayList<>();

    public EntityInterface() {
        entityList.add(0, SpecificData.ENTITY_NAME_1);
        entityList.add(1, SpecificData.ENTITY_NAME_2);
        entityList.add(2, SpecificData.ENTITY_NAME_3);
    }

    public void addEntity(String entName, List<String> entData){
        switch (entName){
            case SpecificData.ENTITY_NAME_1:
                locationList.add(new Location(entData));
                break;
            case SpecificData.ENTITY_NAME_2:
                meterList.add(new Meter(entData));
                break;
            case SpecificData.ENTITY_NAME_3:
                measurementList.add(new Measurement(entData));
                break;
            default:
                break;
        }

    }

    public List<String> getEntityList() {
        return entityList;
    }
}
