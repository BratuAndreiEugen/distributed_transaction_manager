package com.example.mfpc.repo;

import com.example.mfpc.domain.Flight;
import com.example.mfpc.domain.Ticket;
import com.example.mfpc.domain.TravelInsurance;
import com.example.mfpc.domain.User;
import com.example.mfpc.domain.enums.InsuranceType;
import com.example.mfpc.domain.enums.UserType;
import com.example.mfpc.repo.utils.*;
import com.example.mfpc.repo.utils.enums.LockType;
import com.example.mfpc.repo.utils.enums.TransactionStatus;
import com.example.mfpc.repo.utils.exceptions.BusinessRuleException;
import com.example.mfpc.repo.utils.exceptions.DeadlockVictimException;
import com.example.mfpc.web.dto.InsuredUserDto;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Repository
public class TransactionClientRepository {
    private final JdbcTemplate db1;
    private final JdbcTemplate db2;
    private final String MULTIPLE_ROWS = "00000000-0000-0000-0000-000000000000";
    private TransactionManager transactionManager;
    private AtomicInteger lastTransactionId;

    public TransactionClientRepository(
            @Qualifier("jdbcTemplate1") JdbcTemplate db1,
            @Qualifier("jdbcTemplate2") JdbcTemplate db2,
            TransactionManager transactionManager) {
        this.db1 = db1;
        this.db2 = db2;
        this.transactionManager = transactionManager;
        this.lastTransactionId  = new AtomicInteger(0);
    }



    public List<Flight> getAllFlights(Boolean sleepy) throws InterruptedException {
        SQLInstruction instruction = SQLInstruction.builder()
                .instructionString("SELECT id, departure, destination, airline, departure_date, arrival_date, total_seats, available_seats, price FROM flights")
                .instructionParams(new ArrayList<>())
                .rollbackString("NONE")
                .tableName("flights")
                .executed(false)
                .dbClient(db1)
                .build();

        AppLevelTransaction transaction = new AppLevelTransaction(lastTransactionId.incrementAndGet(), TransactionStatus.ACTIVE, new ArrayList<>(List.of(instruction)));
        transactionManager.addTransaction(transaction);

        try {
            List<List<Map<String, Object>>> results = transactionManager.dynamicallyExecuteTransaction(transaction);
            if(sleepy)
                Thread.sleep(10000);
            transaction.commit();
            return results.get(0).stream().map(rs -> Flight.builder()
                    .id((UUID) rs.get("id"))
                    .departure((String) rs.get("departure"))
                    .destination((String) rs.get("destination"))
                    .airline((String) rs.get("airline"))
                    .departureDate(rs.get("departure_date").toString())
                    .arrivalDate(rs.get("arrival_date").toString())
                    .totalSeats((Integer) rs.get("total_seats"))
                    .availableSeats((Integer) rs.get("available_seats"))
                    .price((Integer) rs.get("price"))
                    .build()
            ).collect(Collectors.toList());
        } catch (Exception e){
            transaction.abort();
            e.printStackTrace();
            throw e;
        } finally {
            transactionManager.wipeTransaction(transaction);
        }

    }

    public void addFlight(Flight flight, Boolean sleepy) throws InterruptedException {
        SQLInstruction instruction = SQLInstruction.builder()
                .instructionString("INSERT INTO flights (id, departure, destination, airline, departure_date, arrival_date, total_seats, available_seats, price) VALUES (?, ?, ?, ?, ?::TIMESTAMP, ?::TIMESTAMP, ?, ?, ?)")
                .instructionParams(new ArrayList<>(List.of(flight.getId(), flight.getDeparture(), flight.getDestination(), flight.getAirline(),
                        flight.getDepartureDate(), flight.getArrivalDate(), flight.getTotalSeats(), flight.getAvailableSeats(), flight.getPrice())))
                .rollbackString("DELETE FROM flights WHERE id = ?")
                .rollbackParams(new ArrayList<>(List.of(flight.getId())))
                .tableName("flights")
                .resourceId(flight.getId())
                .executed(false)
                .dbClient(db1)
                .build();

        AppLevelTransaction transaction = new AppLevelTransaction(lastTransactionId.incrementAndGet(), TransactionStatus.ACTIVE, new ArrayList<>(List.of(instruction)));
        transactionManager.addTransaction(transaction);

        try{
            List<List<Map<String, Object>>> results = transactionManager.dynamicallyExecuteTransaction(transaction);
            if(sleepy)
                Thread.sleep(10000);
            transaction.commit();
        }catch (Exception e){
            transaction.abort();
            e.printStackTrace();
            throw e;
        } finally {
            transactionManager.wipeTransaction(transaction);
        }
    }

    public void simpleBuyTicket(UUID userId, UUID flightId, Integer preferedSeat, Boolean sleepy) throws InterruptedException {
        SQLInstruction instruction1 = SQLInstruction.builder()
                .instructionString("UPDATE flights SET available_seats = available_seats - 1 WHERE id = ?")
                .instructionParams(new ArrayList<>(List.of(flightId)))
                .rollbackString("UPDATE flights SET available_seats = available_seats + 1 WHERE id = ?")
                .rollbackParams(new ArrayList<>(List.of(flightId)))
                .tableName("flights")
                .resourceId(flightId)
                .executed(false)
                .dbClient(db1)
                .build();

        SQLInstruction instruction2 = SQLInstruction.builder()
                .instructionString("SELECT id, seat_number, user_id, flight_id FROM tickets WHERE flight_id = ? AND seat_number = ?")
                .instructionParams(new ArrayList<>(List.of(flightId, preferedSeat)))
                .rollbackString("NONE")
                .tableName("tickets")
                .executed(false)
                .dbClient(db1)
                .build();

        UUID newTicketId = UUID.randomUUID();
        SQLInstruction instruction3 = SQLInstruction.builder()
                .resourceId(newTicketId)
                .instructionString("INSERT INTO tickets (id, seat_number, user_id, flight_id) VALUES (?, ?, ?, ?)")
                .instructionParams(new ArrayList<>(List.of(newTicketId, preferedSeat, userId, flightId)))
                .rollbackString("DELETE FROM tickets WHERE id = ?")
                .rollbackParams(new ArrayList<>(List.of(newTicketId)))
                .tableName("tickets")
                .executed(false)
                .dbClient(db1)
                .build();



        AppLevelTransaction transaction = new AppLevelTransaction(lastTransactionId.incrementAndGet(), TransactionStatus.ACTIVE, new ArrayList<>(List.of(instruction1, instruction2, instruction3)));
        transactionManager.addTransaction(transaction);

        try {
            transactionManager.acquireLock(transaction, instruction1);
            instruction1.getDbClient().update(instruction1.getInstructionString(), instruction1.getInstructionParams().toArray());
            instruction1.setExecuted(true);

            if(sleepy)
                Thread.sleep(10000);

            transactionManager.acquireLock(transaction, instruction2);

            List<ResultSet> rs = instruction2.getDbClient().query(instruction2.getInstructionString(),
                    (rs1, rowNum) -> rs1,
                    instruction2.getInstructionParams().toArray());
            instruction2.setExecuted(true);
            if (!rs.isEmpty()) {
                throw new BusinessRuleException("Seat already taken");
            } else {
                transactionManager.acquireLock(transaction, instruction3);
                instruction3.getDbClient().update(instruction3.getInstructionString(), instruction3.getInstructionParams().toArray());
                instruction3.setExecuted(true);

            }
            transaction.commit();
        }catch (Exception e){
            transaction.abort();
            System.out.println(Arrays.toString(e.getStackTrace()));
            throw e;
        }finally {
            transactionManager.wipeTransaction(transaction);
        }

    }

    public void cancelFlight(UUID flightId, Boolean sleepy) throws SQLException, InterruptedException {
        SQLInstruction instruction1 = SQLInstruction.builder()
                .instructionString("SELECT id, seat_number, user_id, flight_id FROM tickets WHERE flight_id = ?")
                .instructionParams(new ArrayList<>(List.of(flightId)))
                .rollbackString("NONE")
                .tableName("tickets")
                .executed(false)
                .dbClient(db1)
                .build();

        SQLInstruction repeatableInstruction2 = SQLInstruction.builder()
                .instructionString("DELETE FROM tickets WHERE flight_id = ?")
                .instructionParams(new ArrayList<>(List.of(flightId)))
                .rollbackString("TBD")
                .tableName("tickets")
                .resourceId(UUID.fromString(MULTIPLE_ROWS))
                .executed(false)
                .dbClient(db1)
                .build();

        SQLInstruction instruction3 = SQLInstruction.builder()
                .instructionString("SELECT id, departure, destination, airline, departure_date, arrival_date, total_seats, available_seats, price FROM flights WHERE id = ?")
                .instructionParams(new ArrayList<>(List.of(flightId)))
                .rollbackString("NONE")
                .tableName("flights")
                .executed(false)
                .dbClient(db1)
                .build();

        SQLInstruction instruction4 = SQLInstruction.builder()
                .instructionString("DELETE FROM flights WHERE id = ?")
                .instructionParams(new ArrayList<>(List.of(flightId)))
                .rollbackString("INSERT INTO flights (id, departure, destination, airline, departure_date, arrival_date, total_seats, available_seats, price) VALUES (?, ?, ?, ?, ?::TIMESTAMP, ?::TIMESTAMP, ?, ?, ?)")
                .tableName("flights")
                .resourceId(flightId)
                .executed(false)
                .dbClient(db1)
                .build();



        AppLevelTransaction transaction = new AppLevelTransaction(lastTransactionId.incrementAndGet(), TransactionStatus.ACTIVE, new ArrayList<>(List.of(instruction1, repeatableInstruction2, instruction3, instruction4)));
        transactionManager.addTransaction(transaction);

        try {
            transactionManager.acquireLock(transaction, instruction1);
            List<Ticket> tickets = instruction1.getDbClient().query(instruction1.getInstructionString(),
                    (rs1, rowNum) -> new Ticket(
                            UUID.fromString(rs1.getString("id")),
                            rs1.getInt("seat_number"),
                            UUID.fromString(rs1.getString("user_id")),
                            UUID.fromString(rs1.getString("flight_id"))
                    ),
                    instruction1.getInstructionParams().toArray());
            instruction1.setExecuted(true);

            String sql = "";
            Boolean nothingToInsert = true;
            List<Object> params = new ArrayList<>();
            for(Ticket t: tickets){
                if(nothingToInsert){
                    nothingToInsert = false;
                    sql += "INSERT INTO tickets (id, seat_number, user_id, flight_id) VALUES";
                }
                sql = sql.concat("(?, ?, ?, ?),");
                params.add(t.getId());
                params.add(t.getSeatNumber());
                params.add(t.getUserId());
                params.add(t.getFlightId());
            }
            if(nothingToInsert)
                repeatableInstruction2.setRollbackString("NONE");
            else {
                sql = sql.substring(0, sql.length() - 1);
                repeatableInstruction2.setRollbackString(sql);
                repeatableInstruction2.setRollbackParams(params);
            }

            transactionManager.acquireLock(transaction, repeatableInstruction2);

            repeatableInstruction2.getDbClient().update(repeatableInstruction2.getInstructionString(), repeatableInstruction2.getInstructionParams().toArray());
            repeatableInstruction2.setExecuted(true);

            if(sleepy)
                Thread.sleep(10000);

            transactionManager.acquireLock(transaction, instruction3);

            List<Flight> flights = instruction3.getDbClient().query(instruction3.getInstructionString(),
                    (rs, rowNum) -> new Flight(
                            rs.getObject("id", UUID.class),
                            rs.getString("departure"),
                            rs.getString("destination"),
                            rs.getString("airline"),
                            rs.getString("departure_date"),
                            rs.getString("arrival_date"),
                            rs.getInt("total_seats"),
                            rs.getInt("available_seats"),
                            rs.getInt("price")
                    ),
                    instruction3.getInstructionParams().toArray());
            instruction3.setExecuted(true);
            Flight flight = flights.getFirst();
            instruction4.setRollbackParams(List.of(flight.getId(), flight.getDeparture(), flight.getDestination(), flight.getAirline(), flight.getDepartureDate(), flight.getArrivalDate(), flight.getTotalSeats(), flight.getAvailableSeats(), flight.getPrice()));

            transactionManager.acquireLock(transaction, instruction4);

            instruction4.getDbClient().update(instruction4.getInstructionString(), instruction4.getInstructionParams().toArray());
            instruction4.setExecuted(true);

            transaction.commit();
        }catch (Exception e){
            transaction.abort();
            System.out.println(Arrays.toString(e.getStackTrace()));
            throw e;
        }finally {
            transactionManager.wipeTransaction(transaction);
        }

    }

    public void buyTicketAndInsurance(UUID userId, UUID flightId, Integer preferedSeat, InsuranceType insuranceType, String endDate, Boolean sleepy) throws InterruptedException {
        SQLInstruction instruction1 = SQLInstruction.builder()
                .instructionString("UPDATE flights SET available_seats = available_seats - 1 WHERE id = ?")
                .instructionParams(new ArrayList<>(List.of(flightId)))
                .rollbackString("UPDATE flights SET available_seats = available_seats + 1 WHERE id = ?")
                .rollbackParams(new ArrayList<>(List.of(flightId)))
                .tableName("flights")
                .resourceId(flightId)
                .executed(false)
                .dbClient(db1)
                .build();

        SQLInstruction instruction2 = SQLInstruction.builder()
                .instructionString("SELECT id, seat_number, user_id, flight_id FROM tickets WHERE flight_id = ? AND seat_number = ?")
                .instructionParams(new ArrayList<>(List.of(flightId, preferedSeat)))
                .rollbackString("NONE")
                .tableName("tickets")
                .executed(false)
                .dbClient(db1)
                .build();

        UUID newTicketId = UUID.randomUUID();
        SQLInstruction instruction3 = SQLInstruction.builder()
                .resourceId(newTicketId)
                .instructionString("INSERT INTO tickets (id, seat_number, user_id, flight_id) VALUES (?, ?, ?, ?)")
                .instructionParams(new ArrayList<>(List.of(newTicketId, preferedSeat, userId, flightId)))
                .rollbackString("DELETE FROM tickets WHERE id = ?")
                .rollbackParams(new ArrayList<>(List.of(newTicketId)))
                .tableName("tickets")
                .executed(false)
                .dbClient(db1)
                .build();

        SQLInstruction instruction4 = SQLInstruction.builder()
                .instructionString("SELECT id, full_name, email, user_type FROM users WHERE id = ?")
                .instructionParams(new ArrayList<>(List.of(userId)))
                .rollbackString("NONE")
                .tableName("users")
                .executed(false)
                .dbClient(db1)
                .build();

        SQLInstruction instruction5 = SQLInstruction.builder()
                .instructionString("SELECT id, departure, destination, airline, departure_date, arrival_date, total_seats, available_seats, price FROM flights WHERE id = ?")
                .instructionParams(new ArrayList<>(List.of(flightId)))
                .rollbackString("NONE")
                .tableName("flights")
                .executed(false)
                .dbClient(db1)
                .build();

        UUID newInsuranceId = UUID.randomUUID();
        SQLInstruction instruction6 = SQLInstruction.builder()
                .instructionString("INSERT INTO travel_insurances (id, holder_full_name, destination, start_date, end_date, insurance_type) VALUES (?, ?, ?, ?::TIMESTAMP, ?::TIMESTAMP, ?)")
                .instructionParams(new ArrayList<>(List.of(newInsuranceId)))
                .rollbackString("DELETE FROM travel_insurances WHERE id = ?")
                .rollbackParams(new ArrayList<>(List.of(newInsuranceId)))
                .tableName("travel_insurances")
                .resourceId(newInsuranceId)
                .executed(false)
                .dbClient(db2)
                .build();

        AppLevelTransaction transaction = new AppLevelTransaction(lastTransactionId.incrementAndGet(), TransactionStatus.ACTIVE, new ArrayList<>(List.of(instruction1, instruction2, instruction3, instruction4, instruction5, instruction6)));
        transactionManager.addTransaction(transaction);

        try {
            transactionManager.acquireLock(transaction, instruction1);
            instruction1.getDbClient().update(instruction1.getInstructionString(), instruction1.getInstructionParams().toArray());
            instruction1.setExecuted(true);

            if(sleepy)
                Thread.sleep(10000);

            transactionManager.acquireLock(transaction, instruction2);

            List<ResultSet> rs = instruction2.getDbClient().query(instruction2.getInstructionString(),
                    (rs1, rowNum) -> rs1,
                    instruction2.getInstructionParams().toArray());
            instruction2.setExecuted(true);
            if (!rs.isEmpty()) {
                throw new BusinessRuleException("Seat already taken");
            } else {
                transactionManager.acquireLock(transaction, instruction3);
                instruction3.getDbClient().update(instruction3.getInstructionString(), instruction3.getInstructionParams().toArray());
                instruction3.setExecuted(true);

                transactionManager.acquireLock(transaction, instruction4);
                List<User> users = instruction4.getDbClient().query(instruction4.getInstructionString(),
                        (rs1, rowNum) -> new User(
                                UUID.fromString(rs1.getString("id")),
                                rs1.getString("full_name"),
                                rs1.getString("email"),
                                UserType.valueOf(rs1.getString("user_type"))
                        ),
                        instruction4.getInstructionParams().toArray());
                instruction4.setExecuted(true);

                transactionManager.acquireLock(transaction, instruction5);
                List<Flight> flights = instruction5.getDbClient().query(instruction5.getInstructionString(),
                        (rs1, rowNum) -> new Flight(
                                rs1.getObject("id", UUID.class),
                                rs1.getString("departure"),
                                rs1.getString("destination"),
                                rs1.getString("airline"),
                                rs1.getString("departure_date"),
                                rs1.getString("arrival_date"),
                                rs1.getInt("total_seats"),
                                rs1.getInt("available_seats"),
                                rs1.getInt("price")
                        ),
                        instruction5.getInstructionParams().toArray());
                instruction5.setExecuted(true);

                instruction6.getInstructionParams().add(users.getFirst().getFullName());
                instruction6.getInstructionParams().add(flights.getFirst().getDestination());
                instruction6.getInstructionParams().add(flights.getFirst().getArrivalDate());
                instruction6.getInstructionParams().add(endDate);
                instruction6.getInstructionParams().add(insuranceType.toString());

                transactionManager.acquireLock(transaction, instruction6);
                instruction6.getDbClient().update(instruction6.getInstructionString(), instruction6.getInstructionParams().toArray());
                instruction6.setExecuted(true);
            }
            transaction.commit();
        }catch (Exception e){
            transaction.abort();
            System.out.println(Arrays.toString(e.getStackTrace()));
            throw e;
        }finally {
            transactionManager.wipeTransaction(transaction);
        }
    }

    public void addInsuredUser(InsuredUserDto insuredUserDto, Boolean sleepy) throws InterruptedException {
        UUID newUserId = UUID.randomUUID();
        SQLInstruction instruction1 = SQLInstruction.builder()
                .instructionString("INSERT INTO users (id, full_name, email, password, user_type) VALUES (?, ?, ?, ?, ?)")
                .instructionParams(new ArrayList<>(List.of(newUserId, insuredUserDto.getFullName(), insuredUserDto.getEmail(), insuredUserDto.getPassword(), insuredUserDto.getUserType().toString())))
                .rollbackString("DELETE FROM users WHERE id = ?")
                .rollbackParams(new ArrayList<>(List.of(newUserId)))
                .tableName("users")
                .resourceId(newUserId)
                .executed(false)
                .dbClient(db1)
                .build();

        UUID newInsuranceId = UUID.randomUUID();
        SQLInstruction instruction2 = SQLInstruction.builder()
                .instructionString("INSERT INTO travel_insurances (id, holder_full_name, destination, start_date, end_date, insurance_type) VALUES (?, ?, ?, ?::TIMESTAMP, ?::TIMESTAMP, ?)")
                .instructionParams(new ArrayList<>(List.of(newUserId, insuredUserDto.getFullName(), insuredUserDto.getContinent(), insuredUserDto.getStartDate(), insuredUserDto.getEndDate(), insuredUserDto.getInsuranceType().toString())))
                .rollbackString("DELETE FROM travel_insurances WHERE id = ?")
                .rollbackParams(new ArrayList<>(List.of(newInsuranceId)))
                .tableName("travel_insurances")
                .resourceId(newInsuranceId)
                .executed(false)
                .dbClient(db2)
                .build();

        AppLevelTransaction transaction = new AppLevelTransaction(lastTransactionId.incrementAndGet(), TransactionStatus.ACTIVE, new ArrayList<>(List.of(instruction1, instruction2)));
        transactionManager.addTransaction(transaction);

        try {
            List<List<Map<String, Object>>> results = transactionManager.dynamicallyExecuteTransaction(transaction);
            if(sleepy)
                Thread.sleep(10000);
            transaction.commit();
        } catch (Exception e){
            transaction.abort();
            e.printStackTrace();
            throw e;
        } finally {
            transactionManager.wipeTransaction(transaction);
        }
    }

    public List<Ticket> getAllTickets(Boolean sleepy) throws InterruptedException {
        SQLInstruction instruction = SQLInstruction.builder()
                .instructionString("SELECT id, seat_number, user_id, flight_id FROM tickets")
                .instructionParams(new ArrayList<>())
                .rollbackString("NONE")
                .tableName("tickets")
                .executed(false)
                .dbClient(db1)
                .build();

        AppLevelTransaction transaction = new AppLevelTransaction(lastTransactionId.incrementAndGet(), TransactionStatus.ACTIVE, new ArrayList<>(List.of(instruction)));
        transactionManager.addTransaction(transaction);

        try {
            List<List<Map<String, Object>>> results = transactionManager.dynamicallyExecuteTransaction(transaction);
            if(sleepy)
                Thread.sleep(10000);
            transaction.commit();
            return results.getFirst().stream().map(rs -> new Ticket((UUID) rs.get("id"), (Integer) rs.get("seat_number"), (UUID) rs.get("user_id"), (UUID) rs.get("flight_id"))
            ).collect(Collectors.toList());
        } catch (Exception e){
            transaction.abort();
            e.printStackTrace();
            throw e;
        } finally {
            transactionManager.wipeTransaction(transaction);
        }

    }

    public List<User> getAllUsers(Boolean sleepy) throws InterruptedException {
        SQLInstruction instruction = SQLInstruction.builder()
                .instructionString("SELECT id, full_name, email, user_type FROM users")
                .instructionParams(new ArrayList<>())
                .rollbackString("NONE")
                .tableName("users")
                .executed(false)
                .dbClient(db1)
                .build();


        AppLevelTransaction transaction = new AppLevelTransaction(lastTransactionId.incrementAndGet(), TransactionStatus.ACTIVE, new ArrayList<>(List.of(instruction)));
        transactionManager.addTransaction(transaction);

        try {
            List<List<Map<String, Object>>> results = transactionManager.dynamicallyExecuteTransaction(transaction);
            if(sleepy)
                Thread.sleep(10000);
            transaction.commit();
            return results.getFirst().stream().map(rs -> new User((UUID) rs.get("id"), (String) rs.get("full_name"), (String) rs.get("email"), UserType.valueOf((String) rs.get("user_type")))
            ).collect(Collectors.toList());
        } catch (Exception e){
            transaction.abort();
            e.printStackTrace();
            throw e;
        } finally {
            transactionManager.wipeTransaction(transaction);
        }
    }

    public List<TravelInsurance> getAllTravelInsurances(Boolean sleepy) throws InterruptedException {
        SQLInstruction instruction = SQLInstruction.builder()
                .instructionString("SELECT id, holder_full_name, destination, start_date, end_date, insurance_type FROM travel_insurances")
                .instructionParams(new ArrayList<>())
                .rollbackString("NONE")
                .tableName("travel_insurances")
                .executed(false)
                .dbClient(db2)
                .build();

        AppLevelTransaction transaction = new AppLevelTransaction(lastTransactionId.incrementAndGet(), TransactionStatus.ACTIVE, new ArrayList<>(List.of(instruction)));
        transactionManager.addTransaction(transaction);

        try {
            List<List<Map<String, Object>>> results = transactionManager.dynamicallyExecuteTransaction(transaction);
            if(sleepy)
                Thread.sleep(10000);
            transaction.commit();
            return results.getFirst().stream().map(rs -> new TravelInsurance((UUID) rs.get("id"), (String) rs.get("holder_full_name"), (String) rs.get("destination"), rs.get("start_date").toString(), rs.get("end_date").toString(), InsuranceType.valueOf((String) rs.get("insurance_type")))
            ).collect(Collectors.toList());
        } catch (Exception e){
            transaction.abort();
            e.printStackTrace();
            throw e;
        } finally {
            transactionManager.wipeTransaction(transaction);
        }
    }

}
