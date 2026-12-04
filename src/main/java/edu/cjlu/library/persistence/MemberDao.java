package edu.cjlu.library.persistence;

import edu.cjlu.library.domain.Member;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class MemberDao {
    public void insert(Connection connection, Member member) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO MEMBERS VALUES (?, ?)")) {
            statement.setString(1, member.id());
            statement.setString(2, member.name());
            statement.executeUpdate();
        }
    }

    public boolean exists(Connection connection, String id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT ID FROM MEMBERS WHERE ID = ?")) {
            statement.setString(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    public List<Member> list(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT ID, NAME FROM MEMBERS ORDER BY ID");
             ResultSet rows = statement.executeQuery()) {
            List<Member> members = new ArrayList<>();
            while (rows.next()) {
                members.add(new Member(rows.getString("ID"), rows.getString("NAME")));
            }
            return members;
        }
    }
}
