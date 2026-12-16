package xyz.catuns.spring.base.properties;

/*
 * Open Api Properties
 * @author Devin Catuns
 */
public class OpenApiProperties {
    /*
     * Open Api Title
     */
    private String title;
    /*
     * Open Api Version
     */
    private String version;
    /*
     * Open Api Email
     */
    private String email;
    /*
     * Open Api Description
     */
    private String description;
    /*
     * Open Api url
     */
    private String url;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }
}
