package com.example.disablecommand;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;

/**
 * Removes top-level commands from a Brigadier command tree.
 *
 * <p>Brigadier has no public "remove" method, so this class edits the three maps that every node keeps its
 * children in ({@code children}, {@code literals} and {@code arguments}) through reflection. It deliberately
 * knows nothing about Minecraft itself.
 */
final class CommandRemover {
	private static final Field CHILDREN = childMap("children");
	private static final Field LITERALS = childMap("literals");
	private static final Field ARGUMENTS = childMap("arguments");

	/**
	 * @param removed every name taken out of the tree: the requested commands plus any aliases of them
	 * @param missing requested names that are not registered
	 */
	record Result(List<String> removed, List<String> missing) {
	}

	private CommandRemover() {
	}

	/**
	 * Proves on a throw-away command tree that removal really works with the Brigadier version in use.
	 * Called at start-up so that a problem stops the server loudly instead of silently leaving a command enabled.
	 */
	static void selfTest() {
		CommandDispatcher<Object> dispatcher = new CommandDispatcher<>();
		dispatcher.register(LiteralArgumentBuilder.literal("probe"));

		Result result = remove(dispatcher, List.of("probe"));

		boolean gone = dispatcher.getRoot().getChild("probe") == null
				&& dispatcher.parse("probe", new Object()).getContext().getNodes().isEmpty();
		if (!gone || !result.removed().equals(List.of("probe"))) {
			throw new IllegalStateException("Removing commands from Brigadier's command tree did not work.");
		}
	}

	static <S> Result remove(CommandDispatcher<S> dispatcher, Collection<String> names) {
		RootCommandNode<S> root = dispatcher.getRoot();
		List<String> removed = new ArrayList<>();
		List<String> missing = new ArrayList<>();

		for (String name : names) {
			CommandNode<S> target = root.getChild(name);

			if (target == null) {
				// Already removed as the alias of an earlier entry? Then it is not "missing".
				if (!removed.contains(name)) {
					missing.add(name);
				}
				continue;
			}

			detach(root, name);
			removed.add(name);

			// Aliases such as /tp (-> /teleport) are separate top-level nodes that redirect to the original.
			Deque<CommandNode<S>> pending = new ArrayDeque<>();
			pending.add(target);
			while (!pending.isEmpty()) {
				CommandNode<S> gone = pending.poll();
				for (CommandNode<S> child : new ArrayList<>(root.getChildren())) {
					if (child.getRedirect() == gone) {
						detach(root, child.getName());
						removed.add(child.getName());
						pending.add(child);
					}
				}
			}
		}

		return new Result(List.copyOf(removed), List.copyOf(missing));
	}

	private static <S> void detach(CommandNode<S> parent, String name) {
		try {
			((Map<?, ?>) CHILDREN.get(parent)).remove(name);
			((Map<?, ?>) LITERALS.get(parent)).remove(name);
			((Map<?, ?>) ARGUMENTS.get(parent)).remove(name);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException("Cannot edit Brigadier's command tree", e);
		}
	}

	private static Field childMap(String name) {
		try {
			Field field = CommandNode.class.getDeclaredField(name);
			field.setAccessible(true);
			return field;
		} catch (ReflectiveOperationException | RuntimeException e) {
			throw new IllegalStateException("Brigadier's CommandNode has no usable field named '" + name + "'", e);
		}
	}
}
