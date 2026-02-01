package com.example.mfpc.repo;

import com.example.mfpc.domain.Flight;
import com.example.mfpc.domain.Ticket;
import com.example.mfpc.domain.TravelInsurance;
import com.example.mfpc.domain.User;
import com.example.mfpc.domain.enums.InsuranceType;
import com.example.mfpc.domain.enums.UserType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class TestTransactionClientRepository {
    private final JdbcTemplate db1;
    private final JdbcTemplate db2;

    public TestTransactionClientRepository(
            @Qualifier("jdbcTemplate1") JdbcTemplate db1,
            @Qualifier("jdbcTemplate2") JdbcTemplate db2) {
        this.db1 = db1;
        this.db2 = db2;
    }

    public List<User> testGetUsers(){
        String sql = "SELECT id, full_name, email, password, user_type FROM users";

        return db1.query(sql, (rs, rowNum) -> new User(
                UUID.fromString(rs.getString("id")),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("password"),
                UserType.valueOf(rs.getString("user_type"))
        ));
    }

    public List<Flight> testGetFlights(){
        String sql = "SELECT id, departure, destination, airline, departure_date, arrival_date, total_seats, available_seats, price FROM flights";

        return db1.query(sql, (rs, rowNum) -> new Flight(
                UUID.fromString(rs.getString("id")),
                rs.getString("departure"),
                rs.getString("destination"),
                rs.getString("airline"),
                rs.getString("departure_date"),
                rs.getString("arrival_date"),
                rs.getInt("total_seats"),
                rs.getInt("available_seats"),
                rs.getInt("price")
        ));
    }

    public List<Ticket> testGetTickets(){
        String sql = "SELECT id, seat_number, user_id, flight_id FROM tickets";

        return db1.query(sql, (rs, rowNum) -> new Ticket(
                UUID.fromString(rs.getString("id")),
                rs.getInt("seat_number"),
                UUID.fromString(rs.getString("user_id")),
                UUID.fromString(rs.getString("flight_id"))
        ));
    }

    public List<TravelInsurance> testGetInsurances(){
        String sql = "SELECT id, holder_full_name, destination, start_date, end_date, insurance_type FROM travel_insurances";
        return db2.query(sql, (rs, rowNum) -> new TravelInsurance(
                UUID.fromString(rs.getString("id")),
                rs.getString("holder_full_name"),
                rs.getString("destination"),
                rs.getString("start_date"),
                rs.getString("end_date"),
                InsuranceType.valueOf(rs.getString("insurance_type"))
        ));
    }

}
