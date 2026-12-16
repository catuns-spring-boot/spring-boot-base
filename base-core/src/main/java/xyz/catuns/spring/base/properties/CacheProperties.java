package xyz.catuns.spring.base.properties;

import java.time.Duration;

public class CacheProperties {
    /*
     * Cache Name
     */
    private String name;

    /*
     * Cache Time to live
     */
    private Duration ttl;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Duration getTtl() {
        return ttl;
    }

    public void setTtl(Duration ttl) {
        this.ttl = ttl;
    }
}
