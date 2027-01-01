package quarryopt;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;

// Shared by both mixin configs, so it mustn't reference game or mod classes.

public final class QuarryOptMixinPlugin implements IMixinConfigPlugin {

    private static final String BLOCK = "net/minecraft/block/Block";
    private static final String ENTITY_ITEM = "net/minecraft/entity/item/EntityItem";
    private static final String NON_NULL_LIST = "net/minecraft/util/NonNullList";
    private static final String RANDOM = "java/util/Random";
    private static final String BOOLEAN = "java/lang/Boolean";
    private static final String THREAD_LOCAL = "java/lang/ThreadLocal";
    private static final String GET_OBJECT = "()Ljava/lang/Object;";
    private static final String SPAWN_HANDLER = "quarryopt$tryCaptureDrop";
    private static final String XP_START_HANDLER = "quarryopt$startXpCapture";
    private static final String HARVEST_HANDLER = "quarryopt$harvestBlock";
    private static final int SPAWN_POSITION_ROLLS = 3;
    private static final int FORGE_CAPTURE_LENGTH = 12;
    private static final int STACK_PARAMETER = 2;

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith("MixinFilterGhostStackCache")) {
            MixinStatus.markApplied("filter");
        } else if (mixinClassName.endsWith("MixinChunkResetRadius")) {
            MixinStatus.markApplied("chunk");
        } else if (mixinClassName.endsWith("MixinBlock")) {
            if (isSpawnHookPlaced(targetClass)) {
                MixinStatus.markDropCaptureHookVerified(DropCaptureHook.BLOCK_SPAWN);
            }
        } else if (mixinClassName.endsWith("MixinTileQuarry")) {
            if (countCalls(targetClass, XP_START_HANDLER) == 1 && countCalls(targetClass, HARVEST_HANDLER) == 1) {
                MixinStatus.markDropCaptureHookVerified(DropCaptureHook.QUARRY_HARVEST);
            }
        } else if (mixinClassName.endsWith(".ItemCaptureHandlerAccessor")) {
            MixinStatus.markDropCaptureHookVerified(DropCaptureHook.ITEM_CAPTURE);
        } else if (mixinClassName.endsWith(".XPCaptureHandlerAccessor")) {
            MixinStatus.markDropCaptureHookVerified(DropCaptureHook.XP_CAPTURE);
        }
    }

    private static boolean isSpawnHookPlaced(ClassNode block) {
        if (countCalls(block, SPAWN_HANDLER) != 1) {
            return false;
        }
        for (MethodNode method : block.methods) {
            if (countCalls(method, SPAWN_HANDLER) == 1) {
                return isSpawnHookPlaced(method);
            }
        }
        return false;
    }

    // Confirms the hook runs after Forge's capture branch and the position rolls,
    // but before the item entity is created.

    private static boolean isSpawnHookPlaced(MethodNode spawnAsEntity) {
        List<AbstractInsnNode> code = getInstructions(spawnAsEntity);
        int capture = findForgeCapture(code);
        if (capture < 0) {
            return false;
        }
        boolean hookReached = false;
        int rolls = 0;
        int entities = 0;
        for (AbstractInsnNode node : code.subList(capture + FORGE_CAPTURE_LENGTH, code.size())) {
            if (isCallTo(node, SPAWN_HANDLER)) {
                hookReached = rolls == SPAWN_POSITION_ROLLS && entities == 0;
            } else if (isCallTo(node, RANDOM, "nextFloat", "()F")) {
                rolls++;
            } else if (isType(node, Opcodes.NEW, ENTITY_ITEM)) {
                entities++;
            }
        }
        return hookReached && rolls == SPAWN_POSITION_ROLLS && entities == 1;
    }

    // Skipping labels, frames and line numbers keeps the fixed offsets accurate.

    private static List<AbstractInsnNode> getInstructions(MethodNode method) {
        List<AbstractInsnNode> code = new ArrayList<>();
        for (AbstractInsnNode node = method.instructions.getFirst(); node != null; node = node.getNext()) {
            if (node.getOpcode() >= 0) {
                code.add(node);
            }
        }
        return code;
    }

    // Gives the index of Forge's capture branch, or -1 if it can't be verified.

    private static int findForgeCapture(List<AbstractInsnNode> code) {
        for (int i = 0; i + FORGE_CAPTURE_LENGTH < code.size(); i++) {
            if (isBlockFieldRead(code.get(i), "captureDrops")) {
                return isForgeCapture(code, i) && !isSkipped(code, i) ? i : -1;
            }
        }
        return -1;
    }

    // Jumping to a return is harmless, but a jump further ahead could bypass Forge's check.

    private static boolean isSkipped(List<AbstractInsnNode> code, int capture) {
        for (AbstractInsnNode node : code.subList(0, capture)) {
            if (node instanceof JumpInsnNode) {
                AbstractInsnNode target = getTarget((JumpInsnNode) node);
                if (!isReturn(target) && code.indexOf(target) > capture) {
                    return true;
                }
            }
        }
        return false;
    }

    // Matches the bytecode where Forge puts a captured stack in its own list and returns.

    private static boolean isForgeCapture(List<AbstractInsnNode> code, int start) {
        AbstractInsnNode skip = code.get(start + 4);
        AbstractInsnNode stack = code.get(start + 8);
        return isCallTo(code.get(start + 1), THREAD_LOCAL, "get", GET_OBJECT)
                && isType(code.get(start + 2), Opcodes.CHECKCAST, BOOLEAN)
                && isCallTo(code.get(start + 3), BOOLEAN, "booleanValue", "()Z")
                && skip.getOpcode() == Opcodes.IFEQ
                && getTarget((JumpInsnNode) skip) == code.get(start + FORGE_CAPTURE_LENGTH)
                && isBlockFieldRead(code.get(start + 5), "capturedDrops")
                && isCallTo(code.get(start + 6), THREAD_LOCAL, "get", GET_OBJECT)
                && isType(code.get(start + 7), Opcodes.CHECKCAST, NON_NULL_LIST)
                && stack.getOpcode() == Opcodes.ALOAD && ((VarInsnNode) stack).var == STACK_PARAMETER
                && isCallTo(code.get(start + 9), NON_NULL_LIST, "add", "(Ljava/lang/Object;)Z")
                && code.get(start + 10).getOpcode() == Opcodes.POP
                && isReturn(code.get(start + 11));
    }

    // Finds the first real instruction at a jump target. 
    // Null means the method ends there.

    @Nullable
    private static AbstractInsnNode getTarget(JumpInsnNode jump) {
        AbstractInsnNode node = jump.label;
        while (node != null && node.getOpcode() < 0) {
            node = node.getNext();
        }
        return node;
    }

    private static boolean isReturn(@Nullable AbstractInsnNode node) {
        return node != null && node.getOpcode() == Opcodes.RETURN;
    }

    private static boolean isBlockFieldRead(AbstractInsnNode node, String name) {
        if (node.getOpcode() != Opcodes.GETSTATIC) {
            return false;
        }
        FieldInsnNode field = (FieldInsnNode) node;
        return BLOCK.equals(field.owner) && name.equals(field.name) && ("L" + THREAD_LOCAL + ";").equals(field.desc);
    }

    private static boolean isType(AbstractInsnNode node, int opcode, String type) {
        return node.getOpcode() == opcode && type.equals(((TypeInsnNode) node).desc);
    }

    private static boolean isCallTo(AbstractInsnNode node, String owner, String name, String descriptor) {
        if (!(node instanceof MethodInsnNode)) {
            return false;
        }
        MethodInsnNode call = (MethodInsnNode) node;
        return owner.equals(call.owner) && name.equals(call.name) && descriptor.equals(call.desc);
    }

    private static int countCalls(ClassNode owner, String handler) {
        int calls = 0;
        for (MethodNode method : owner.methods) {
            calls += countCalls(method, handler);
        }
        return calls;
    }

    private static int countCalls(MethodNode method, String handler) {
        int calls = 0;
        for (AbstractInsnNode node = method.instructions.getFirst(); node != null; node = node.getNext()) {
            if (isCallTo(node, handler)) {
                calls++;
            }
        }
        return calls;
    }

    // Mixin adds a prefix to handler names, so only the ending is compared.
    
    private static boolean isCallTo(AbstractInsnNode node, String name) {
        return node instanceof MethodInsnNode && ((MethodInsnNode) node).name.endsWith(name);
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

}
