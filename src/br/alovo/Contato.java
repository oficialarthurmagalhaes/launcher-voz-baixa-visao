package br.alovo;

/** Uma pessoa da agenda. */
public class Contato {
    public final long id;
    public final String nome;
    public final String numero;
    public final boolean favorito;

    public Contato(long id, String nome, String numero, boolean favorito) {
        this.id = id;
        this.nome = nome;
        this.numero = numero;
        this.favorito = favorito;
    }

    @Override
    public String toString() {
        return nome;
    }
}
