package extracells.part;

public class PartDrive extends PartECBase {
    private byte[] cellStatuses = new byte[6];

    public byte[] getCellStatuses() { return cellStatuses; }
    public void setCellStatuses(byte[] statuses) { this.cellStatuses = statuses; }
}
