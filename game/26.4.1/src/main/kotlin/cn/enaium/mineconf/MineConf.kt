/*
 * Copyright 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package cn.enaium.mineconf

import net.fabricmc.fabric.api.client.command.v2.ClientCommands
import net.minecraft.commands.Commands
import net.minecraft.server.permissions.PermissionCheck
import net.minecraft.server.permissions.Permissions

/**
 * @author Enaium
 */
val CLIENT_ROOT = ClientCommands.literal("mineconf")
val SERVER_ROOT =
    Commands.literal("mineconf").requires(Commands.hasPermission(PermissionCheck.Require(Permissions.COMMANDS_OWNER)))