
import java.sql.*;

/** Web-facing version of VehicleManager/ParkingManager: returns JSON instead of printing. */
public class ParkingService {

    static String q(String s) {
        if (s == null) return "null";
        return "\"" + s.replace("\\", "\\\\")
                       .replace("\"", "\\\"")
                       .replace("\n", " ") + "\"";
    }

    // Runs a query and converts every row to a JSON object
    private String rows(String sql, Object... params) throws Exception {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            for (int i = 0; i < params.length; i++) {
                p.setObject(i + 1, params[i]);
            }

            try (ResultSet rs = p.executeQuery()) {
                ResultSetMetaData m = rs.getMetaData();
                StringBuilder sb = new StringBuilder("[");

                while (rs.next()) {
                    if (sb.length() > 1) sb.append(",");
                    sb.append("{");

                    for (int i = 1; i <= m.getColumnCount(); i++) {
                        if (i > 1) sb.append(",");

                        Object o = rs.getObject(i);

                        sb.append(q(m.getColumnLabel(i).toLowerCase()))
                          .append(":")
                          .append(o == null ? "null" :
                                  o instanceof Number ? o.toString() :
                                  q(o.toString()));
                    }

                    sb.append("}");
                }

                return sb.append("]").toString();
            }
        }
    }

    public String slots() throws Exception {
        return rows(
            "SELECT S.SLOT_ID, S.SLOT_NUMBER, S.VEHICLE_TYPE, S.STATUS, V.VEHICLE_NUMBER " +
            "FROM PARKING_SLOTS S " +
            "LEFT JOIN PARKING_RECORDS R ON R.SLOT_ID = S.SLOT_ID AND R.STATUS = 'ACTIVE' " +
            "LEFT JOIN VEHICLES V ON V.VEHICLE_ID = R.VEHICLE_ID " +
            "ORDER BY S.SLOT_ID"
        );
    }

    public String vehicles() throws Exception {
        return rows(
            "SELECT VEHICLE_ID, VEHICLE_NUMBER, OWNER_NAME, PHONE, VEHICLE_TYPE " +
            "FROM VEHICLES ORDER BY VEHICLE_ID DESC"
        );
    }

    public String records() throws Exception {
        return rows(
            "SELECT PR.RECORD_ID, V.VEHICLE_NUMBER, V.VEHICLE_TYPE, S.SLOT_NUMBER, " +
            "PR.ENTRY_TIME, PR.EXIT_TIME, PR.DURATION_HOURS, PR.PARKING_FEE, PR.STATUS " +
            "FROM PARKING_RECORDS PR " +
            "JOIN VEHICLES V ON PR.VEHICLE_ID = V.VEHICLE_ID " +
            "JOIN PARKING_SLOTS S ON PR.SLOT_ID = S.SLOT_ID " +
            "ORDER BY PR.RECORD_ID DESC"
        );
    }

    public void register(String no, String owner, String phone, String type)
            throws Exception {

        no = no == null ? "" : no.trim().toUpperCase();
        type = type == null ? "" : type.trim().toUpperCase();

        if (no.isEmpty() || owner == null || owner.isBlank()) {
            throw new IllegalArgumentException(
                "Vehicle number and owner name are required."
            );
        }

        if (!type.equals("CAR") && !type.equals("BIKE")) {
            throw new IllegalArgumentException(
                "Vehicle type must be CAR or BIKE."
            );
        }

        try (Connection c = DBConnection.getConnection()) {

            try (PreparedStatement p = c.prepareStatement(
                    "SELECT COUNT(*) FROM VEHICLES WHERE VEHICLE_NUMBER = ?")) {

                p.setString(1, no);

                try (ResultSet rs = p.executeQuery()) {
                    rs.next();

                    if (rs.getInt(1) > 0) {
                        throw new IllegalArgumentException(
                            no + " is already registered."
                        );
                    }
                }
            }

            try (PreparedStatement p = c.prepareStatement(
                    "INSERT INTO VEHICLES " +
                    "(VEHICLE_NUMBER, OWNER_NAME, PHONE, VEHICLE_TYPE) " +
                    "VALUES (?, ?, ?, ?)")) {

                p.setString(1, no);
                p.setString(2, owner.trim());
                p.setString(3, phone == null ? "" : phone.trim());
                p.setString(4, type);

                p.executeUpdate();
            }
        }
    }

    /** Returns JSON with the allocated parking slot. */
    public String park(String no) throws Exception {

        no = no == null ? "" : no.trim().toUpperCase();

        try (Connection c = DBConnection.getConnection()) {

            c.setAutoCommit(false);

            try {
                int vid;
                String type;

                // Find registered vehicle
                try (PreparedStatement p = c.prepareStatement(
                        "SELECT VEHICLE_ID, VEHICLE_TYPE " +
                        "FROM VEHICLES WHERE VEHICLE_NUMBER = ?")) {

                    p.setString(1, no);

                    try (ResultSet rs = p.executeQuery()) {

                        if (!rs.next()) {
                            throw new IllegalArgumentException(
                                no + " is not registered. Register it first."
                            );
                        }

                        vid = rs.getInt(1);
                        type = rs.getString(2);
                    }
                }

                // Check whether vehicle is already parked
                try (PreparedStatement p = c.prepareStatement(
                        "SELECT COUNT(*) FROM PARKING_RECORDS " +
                        "WHERE VEHICLE_ID = ? AND STATUS = 'ACTIVE'")) {

                    p.setInt(1, vid);

                    try (ResultSet rs = p.executeQuery()) {
                        rs.next();

                        if (rs.getInt(1) > 0) {
                            throw new IllegalArgumentException(
                                no + " is already parked."
                            );
                        }
                    }
                }

                int sid;
                String snum;

                /*
                 * FIXED QUERY:
                 * Find the first available slot using MIN(SLOT_ID).
                 * Lock the selected row with FOR UPDATE.
                 *
                 * This avoids the ORA-02014 error caused by
                 * FETCH FIRST 1 ROWS ONLY FOR UPDATE.
                 */
                String slotSql =
                    "SELECT SLOT_ID, SLOT_NUMBER " +
                    "FROM PARKING_SLOTS " +
                    "WHERE SLOT_ID = (" +
                    "    SELECT MIN(SLOT_ID) " +
                    "    FROM PARKING_SLOTS " +
                    "    WHERE VEHICLE_TYPE = ? " +
                    "    AND STATUS = 'AVAILABLE'" +
                    ") " +
                    "AND STATUS = 'AVAILABLE' " +
                    "FOR UPDATE";

                try (PreparedStatement p = c.prepareStatement(slotSql)) {

                    p.setString(1, type);

                    try (ResultSet rs = p.executeQuery()) {

                        if (!rs.next()) {
                            throw new IllegalArgumentException(
                                "No " + type + " slot is free right now."
                            );
                        }

                        sid = rs.getInt("SLOT_ID");
                        snum = rs.getString("SLOT_NUMBER");
                    }
                }

                // Mark selected slot as occupied
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE PARKING_SLOTS " +
                        "SET STATUS = 'OCCUPIED' WHERE SLOT_ID = ?")) {

                    p.setInt(1, sid);
                    p.executeUpdate();
                }

                // Create parking record
                try (PreparedStatement p = c.prepareStatement(
                        "INSERT INTO PARKING_RECORDS " +
                        "(VEHICLE_ID, SLOT_ID, ENTRY_TIME, STATUS) " +
                        "VALUES (?, ?, CURRENT_TIMESTAMP, 'ACTIVE')")) {

                    p.setInt(1, vid);
                    p.setInt(2, sid);

                    p.executeUpdate();
                }

                c.commit();

                return "{\"vehicleNumber\":" + q(no) +
                       ",\"vehicleType\":" + q(type) +
                       ",\"slot\":" + q(snum) + "}";

            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Returns JSON receipt with duration and parking fee. */
    public String exit(String no) throws Exception {

        no = no == null ? "" : no.trim().toUpperCase();

        try (Connection c = DBConnection.getConnection()) {

            c.setAutoCommit(false);

            try {
                int rid, sid;
                Timestamp entry;
                String type, snum;

                // Find active parking record
                try (PreparedStatement p = c.prepareStatement(
                        "SELECT PR.RECORD_ID, PR.SLOT_ID, PR.ENTRY_TIME, " +
                        "V.VEHICLE_TYPE, S.SLOT_NUMBER " +
                        "FROM PARKING_RECORDS PR " +
                        "JOIN VEHICLES V ON PR.VEHICLE_ID = V.VEHICLE_ID " +
                        "JOIN PARKING_SLOTS S ON PR.SLOT_ID = S.SLOT_ID " +
                        "WHERE V.VEHICLE_NUMBER = ? " +
                        "AND PR.STATUS = 'ACTIVE'")) {

                    p.setString(1, no);

                    try (ResultSet rs = p.executeQuery()) {

                        if (!rs.next()) {
                            throw new IllegalArgumentException(
                                no + " has no active parking record."
                            );
                        }

                        rid = rs.getInt(1);
                        sid = rs.getInt(2);
                        entry = rs.getTimestamp(3);
                        type = rs.getString(4);
                        snum = rs.getString(5);
                    }
                }

                Timestamp exit = new Timestamp(System.currentTimeMillis());

                double hours =
                    (exit.getTime() - entry.getTime()) /
                    (1000.0 * 60 * 60);

                double fee = new FeeCalculator().calculateFee(type, hours);

                int charged = Math.max(1, (int) Math.ceil(hours));

                // Update parking record
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE PARKING_RECORDS SET " +
                        "EXIT_TIME = ?, DURATION_HOURS = ?, PARKING_FEE = ?, " +
                        "STATUS = 'COMPLETED' WHERE RECORD_ID = ?")) {

                    p.setTimestamp(1, exit);
                    p.setDouble(2, hours);
                    p.setDouble(3, fee);
                    p.setInt(4, rid);

                    p.executeUpdate();
                }

                // Make parking slot available again
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE PARKING_SLOTS " +
                        "SET STATUS = 'AVAILABLE' WHERE SLOT_ID = ?")) {

                    p.setInt(1, sid);
                    p.executeUpdate();
                }

                c.commit();

                return "{\"vehicleNumber\":" + q(no) +
                       ",\"vehicleType\":" + q(type) +
                       ",\"slot\":" + q(snum) +
                       ",\"entry\":" + q(entry.toString()) +
                       ",\"exit\":" + q(exit.toString()) +
                       ",\"hours\":" + String.format("%.2f", hours) +
                       ",\"chargedHours\":" + charged +
                       ",\"fee\":" + fee + "}";

            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        }
    }
}
