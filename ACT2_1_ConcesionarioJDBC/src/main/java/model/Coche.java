package model;

/**
 * Clase modelo para los coches.
 * idPropietario es Integer para que pueda valer null cuando el coche es del concesionario.
 */
public class Coche {
    private String matricula;
    private String marca;
    private String modelo;
    private String extras;
    private double precio;
    private Integer idPropietario;

    public Coche() {
    }

    public Coche(String matricula, String marca, String modelo, String extras, double precio, Integer idPropietario) {
        this.matricula = matricula;
        this.marca = marca;
        this.modelo = modelo;
        this.extras = extras;
        this.precio = precio;
        this.idPropietario = idPropietario;
    }

    public String getMatricula() {
        return matricula;
    }

    public void setMatricula(String matricula) {
        this.matricula = matricula;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public String getExtras() {
        return extras;
    }

    public void setExtras(String extras) {
        this.extras = extras;
    }

    public double getPrecio() {
        return precio;
    }

    public void setPrecio(double precio) {
        this.precio = precio;
    }

    public Integer getIdPropietario() {
        return idPropietario;
    }

    public void setIdPropietario(Integer idPropietario) {
        this.idPropietario = idPropietario;
    }

    @Override
    public String toString() {
        String estado = (idPropietario == null) ? "En concesionario" : "Propietario ID: " + idPropietario;
        return "[" + matricula + "] " + marca + " " + modelo + " | Extras: " + extras + " | Precio: " + precio + "€ | " + estado;
    }
}