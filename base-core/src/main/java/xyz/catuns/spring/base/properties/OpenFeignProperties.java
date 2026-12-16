package xyz.catuns.spring.base.properties;

import org.springframework.boot.context.properties.NestedConfigurationProperty;

import java.util.HashMap;
import java.util.Map;

/*
 * Open Feign Properties
 * @author Devin Catuns
 */
public class OpenFeignProperties {

    /*
     * Open Feign client names
     */
    @NestedConfigurationProperty
    private Map<String, String> clients = new HashMap<>();

    public Map<String, String> getClients() {
        return clients;
    }

    public void setClients(Map<String, String> clients) {
        this.clients = clients;
    }
}
