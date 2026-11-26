package dao;

import model.Conta;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ContaDAO {

    public void inserir(Conta conta) throws SQLException {
        String sql = "INSERT INTO contas (numero, titular, saldo) VALUES (?, ?, ?)";
        try (Connection conn = Conexao.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, conta.getNumero());
            stmt.setString(2, conta.getTitular());
            stmt.setDouble(3, conta.getSaldo());
            stmt.executeUpdate();
        }
    }

    public List<Conta> listar() throws SQLException {
        String sql = "SELECT numero, titular, saldo FROM contas ORDER BY numero";
        List<Conta> contas = new ArrayList<>();
        try (Connection conn = Conexao.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                contas.add(new Conta(rs.getInt("numero"),
                        rs.getString("titular"), rs.getDouble("saldo")));
            }
        }
        return contas;
    }

    public Conta buscarPorNumero(int numero) throws SQLException {
        try (Connection conn = Conexao.getConnection()) {
            return buscarPorNumero(conn, numero);
        }
    }

    public Conta buscarPorNumero(Connection conn, int numero) throws SQLException {
        String sql = "SELECT numero, titular, saldo FROM contas WHERE numero = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, numero);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new Conta(rs.getInt("numero"),
                            rs.getString("titular"), rs.getDouble("saldo"));
                }
            }
        }
        return null;
    }
    
    public Conta buscarPorNumeroComBloqueio(Connection conn, int numero) throws SQLException {
        String sql = "SELECT numero, titular, saldo FROM contas WHERE numero = ? FOR UPDATE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, numero);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new Conta(rs.getInt("numero"),
                            rs.getString("titular"), rs.getDouble("saldo"));
                }
            }
        }
        return null;
    }

   
    public void atualizarSaldo(Connection conn, int numero, double novoSaldo) throws SQLException {
        String sql = "UPDATE contas SET saldo = ? WHERE numero = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setDouble(1, novoSaldo);
            stmt.setInt(2, numero);
            stmt.executeUpdate();
        }
    }
    public boolean atualizarTitular(int numero, String novoTitular) throws SQLException {
        String sql = "UPDATE contas SET titular = ? WHERE numero = ?";
        try (Connection conn = Conexao.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, novoTitular);
            stmt.setInt(2, numero);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean remover(int numero) throws SQLException {
        String sql = "DELETE FROM contas WHERE numero = ?";
        try (Connection conn = Conexao.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, numero);
            return stmt.executeUpdate() > 0;
        }
    }
}
