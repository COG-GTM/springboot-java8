package aero.shopvisit.model;

public class PriceIndexEntry {
    private Long id;
    private String catalog;

    public PriceIndexEntry() {
    }

    @Override
    public String toString() {
        return "PriceIndexEntry{" +
                "id=" + id +
                ", catalog='" + catalog + '\'' +
                '}';
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCatalog() {
        return catalog;
    }

    public void setCatalog(String catalog) {
        this.catalog = catalog;
    }
}
