package extracells.part;

public class PartFluidLevelEmitter extends PartECBase {
    private boolean clientRedstoneOutput;

    public boolean isClientRedstoneOutput() { return clientRedstoneOutput; }
    public void setClientRedstoneOutput(boolean output) { this.clientRedstoneOutput = output; }
}
