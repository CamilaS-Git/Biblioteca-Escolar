package bibliotecaLeMais.model;

public class Reserva {
    private int idReserva;
    private Usuario usuario;
    private Exemplar exemplar;
    private boolean ativa = true;

    public Reserva(int idReserva, Usuario usuario, Exemplar exemplar) {
        this.idReserva = idReserva;
        this.usuario = usuario;
        this.exemplar = exemplar;
    }

    public Exemplar getExemplar() {
        return exemplar;
    }

    public void setExemplar(Exemplar exemplar) {
        this.exemplar = exemplar;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public int getIdReserva() {
        return idReserva;
    }

    public void setIdReserva(int idReserva) {
        this.idReserva = idReserva;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public void setAtiva(boolean ativa) {
        this.ativa = ativa;
    }
}
