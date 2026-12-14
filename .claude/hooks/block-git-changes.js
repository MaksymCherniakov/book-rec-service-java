// PreToolUse hook for Bash: blocks git commands that change the repository (rule "Do NOT" in CENTRAL_RULES.md:
// the user does all git changes themselves). Reading git state (status, diff, log) stays allowed.
// Reads the hook JSON from stdin and answers with a deny decision when a command runs a blocked git subcommand.

const BLOCKED_SUBCOMMANDS = new Set(['push', 'commit', 'add', 'reset', 'merge', 'rebase']);
const GIT_OPTIONS_WITH_VALUE = new Set(['-C', '-c', '--git-dir', '--work-tree', '--namespace', '--exec-path']);

function stripQuotes(token) {
    return token.replace(/^["'`(]+|["'`);]+$/g, '');
}

// returns the blocked subcommand that the command runs, or null
function findBlockedGitSubcommand(command) {
    const segments = command.split(/&&|\|\||[;|\n]/);
    for (const segment of segments) {
        const tokens = segment.trim().split(/\s+/).map(stripQuotes);
        for (let index = 0; index < tokens.length; index++) {
            if (tokens[index] !== 'git') {
                continue;
            }
            let next = index + 1;
            while (next < tokens.length && tokens[next].startsWith('-')) {
                next += GIT_OPTIONS_WITH_VALUE.has(tokens[next]) ? 2 : 1;
            }
            if (BLOCKED_SUBCOMMANDS.has(tokens[next])) {
                return tokens[next];
            }
        }
    }
    return null;
}

function main() {
    let input = '';
    process.stdin.on('data', (chunk) => {
        input += chunk;
    });
    process.stdin.on('end', () => {
        let command = '';
        try {
            command = JSON.parse(input).tool_input?.command ?? '';
        } catch (error) {
            process.exit(0);
        }
        const subcommand = findBlockedGitSubcommand(command);
        if (subcommand === null) {
            process.exit(0);
        }
        process.stdout.write(JSON.stringify({
            hookSpecificOutput: {
                hookEventName: 'PreToolUse',
                permissionDecision: 'deny',
                permissionDecisionReason: `git ${subcommand} is blocked: see "Do NOT" in CENTRAL_RULES.md. `
                    + 'The user does all git changes themselves; leave the changes uncommitted.'
            }
        }));
    });
}

if (require.main === module) {
    main();
}

module.exports = { findBlockedGitSubcommand };
