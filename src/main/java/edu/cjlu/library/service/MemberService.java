package edu.cjlu.library.service;

import edu.cjlu.library.domain.Member;
import edu.cjlu.library.persistence.DerbyDatabase;
import edu.cjlu.library.persistence.MemberDao;
import java.sql.SQLException;
import java.util.List;

public final class MemberService {
    private final DerbyDatabase database;
    private final MemberDao members;

    public MemberService(DerbyDatabase database, MemberDao members) {
        this.database = database;
        this.members = members;
    }

    public void register(String id, String name) throws SQLException {
        Member member = new Member(Input.id(id, "Member ID"), Input.required(name, "Name", 100));
        try {
            database.query(connection -> {
                members.insert(connection, member);
                return null;
            });
        } catch (SQLException exception) {
            if ("23505".equals(exception.getSQLState())) {
                throw new LibraryException("Member ID " + member.id() + " is already registered.");
            }
            throw exception;
        }
    }

    public List<Member> list() throws SQLException {
        return database.query(members::list);
    }
}
