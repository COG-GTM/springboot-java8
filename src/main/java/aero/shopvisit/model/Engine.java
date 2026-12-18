package aero.shopvisit.model;

public class Engine {
    private long id;
    private String esn;
    private String engineModel;

    public Engine(long id, String esn, String engineModel) {
        this.id = id;
        this.esn = esn;
        this.engineModel = engineModel;
    }

    @Override
    public String toString() {
        return "Engine{" +
                "id=" + id +
                ", esn='" + esn + '\'' +
                ", engineModel='" + engineModel + '\'' +
                '}';
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getEsn() {
        return esn;
    }

    public void setEsn(String esn) {
        this.esn = esn;
    }

    public String getEngineModel() {
        return engineModel;
    }

    public void setEngineModel(String engineModel) {
        this.engineModel = engineModel;
    }
}
